package com.example.doomsday.power;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.network.SyncPowerS2C;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PowerManager {
    public static final int HIGH_INSTABILITY = 60;

    private static final AttachmentType<PowerData> DATA = AttachmentRegistry.create(
            DoomsdayHeroes.id("power"),
            b -> b.persistent(PowerData.CODEC).copyOnDeath().initializer(PowerData::new));

    private static final Map<UUID, SyncPowerS2C> LAST_SENT = new HashMap<>();

    public static PowerData data(ServerPlayer player) {
        return player.getAttachedOrCreate(DATA);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server ->
                server.getPlayerList().getPlayers().forEach(PowerManager::tick));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            LAST_SENT.remove(handler.getPlayer().getUUID());
            HeroKit kit = KitRegistry.get(data(handler.getPlayer()).active);
            if (kit != null) kit.onEquip(handler.getPlayer());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.getPlayer();
            HeroKit kit = KitRegistry.get(data(player).active);
            if (kit != null) kit.onRemove(player);
            LAST_SENT.remove(player.getUUID());
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            PowerData d = data(newPlayer);
            HeroKit kit = KitRegistry.get(d.active);
            if (kit != null) kit.onRemove(oldPlayer);
            if (!alive) { // a real death, not returning from the End
                d.energy = PowerData.MAX;
                d.instability = 0;
                d.cooldowns.clear();
            }
            LAST_SENT.remove(newPlayer.getUUID());
            if (kit != null) kit.onEquip(newPlayer);
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player)) return true;
            HeroKit kit = KitRegistry.get(data(player).active);
            return kit == null || kit.allowDamage(player, source, amount);
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (!(entity instanceof ServerPlayer player)) return;
            HeroKit kit = KitRegistry.get(data(player).active);
            if (kit != null) kit.afterDamage(player, source, baseDamage, damageTaken, blocked);
        });
    }

    public static void unlock(ServerPlayer player, HeroKit kit) {
        PowerData d = data(player);
        boolean newlyUnlocked = d.unlocked.add(kit.id());
        select(player, kit.id());
        Component kitName = Component.translatable("kit." + kit.id().getNamespace() + "." + kit.id().getPath());
        player.displayClientMessage(Component.translatable(
                newlyUnlocked ? "message.doomsdayheroes.unlocked" : "message.doomsdayheroes.equipped", kitName), true);
    }

    /** id == null turns powers off. */
    public static void select(ServerPlayer player, Identifier id) {
        PowerData d = data(player);
        if (id != null && (!d.unlocked.contains(id) || KitRegistry.get(id) == null)) return;
        HeroKit old = KitRegistry.get(d.active);
        if (old != null) old.onRemove(player);
        d.active = id;
        HeroKit next = KitRegistry.get(id);
        if (next != null) next.onEquip(player);
        syncNow(player, d);
    }

    public static void use(ServerPlayer player, AbilitySlot slot) {
        if (!player.isAlive() || player.isSpectator()) return;
        PowerData d = data(player);
        HeroKit kit = KitRegistry.get(d.active);
        if (kit == null) { message(player, "no_kit"); return; }
        Ability ability = kit.ability(slot);
        if (ability == null) { message(player, "empty_slot"); return; }
        if (d.cooldowns.containsKey(ability.id())) { message(player, "cooldown"); return; }
        if (d.energy < ability.energyCost()) { message(player, "no_energy"); return; }

        float power = d.instability >= HIGH_INSTABILITY ? 1.5F : 1.0F; // high risk, high reward
        if (!ability.activate(player, power)) return;

        d.energy -= ability.energyCost();
        d.cooldowns.put(ability.id(), ability.cooldownTicks());
        d.instability = Math.min(PowerData.MAX, d.instability + ability.instabilityGain());
        if (d.instability >= PowerData.MAX) backlash(player, d);
        syncNow(player, d);
    }

    private static void backlash(ServerPlayer player, PowerData d) {
        ServerLevel level = player.level();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(player.position());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        player.hurtServer(level, level.damageSources().magic(), 8.0F);
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
        d.energy = 0;
        d.instability = 0;
        message(player, "backlash");
    }

    private static void tick(ServerPlayer player) {
        PowerData d = data(player);
        d.cooldowns.replaceAll((id, ticks) -> ticks - 1);
        d.cooldowns.values().removeIf(ticks -> ticks <= 0);
        if (player.tickCount % 4 == 0 && d.energy < PowerData.MAX) d.energy++;       // 5 per second
        if (player.tickCount % 10 == 0 && d.instability > 0) d.instability--;       // 2 per second

        HeroKit kit = KitRegistry.get(d.active);
        if (kit != null) kit.tick(player);

        if (player.tickCount % 2 == 0) {
            syncNow(player, d);
        }
    }

    private static void syncNow(ServerPlayer player, PowerData d) {
        SyncPowerS2C packet = SyncPowerS2C.of(d);
        if (!packet.equals(LAST_SENT.get(player.getUUID()))
                && ServerPlayNetworking.canSend(player, SyncPowerS2C.TYPE)) {
            ServerPlayNetworking.send(player, packet);
            LAST_SENT.put(player.getUUID(), packet);
        }
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.doomsdayheroes." + key), true);
    }
}
