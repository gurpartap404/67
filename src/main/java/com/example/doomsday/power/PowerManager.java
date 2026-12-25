package com.example.doomsday.power;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.item.ModItems;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.HumanTorchKit;
import com.example.doomsday.kit.IronManKit;
import com.example.doomsday.kit.ScarletWitchKit;
import com.example.doomsday.kit.SpiderManKit;
import com.example.doomsday.kit.ThorKit;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.SyncHeroSuitS2C;
import com.example.doomsday.network.SyncPowerS2C;
import com.example.doomsday.network.SyncSkinVariantS2C;
import com.example.doomsday.network.VfxType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class PowerManager {
    public static final int HIGH_INSTABILITY = 60;

    private static final AttachmentType<PowerData> DATA = AttachmentRegistry.create(
            DoomsdayHeroes.id("power"),
            b -> b.persistent(PowerData.CODEC).copyOnDeath().initializer(PowerData::new));

    private static final Map<UUID, SyncPowerS2C> LAST_SENT = new HashMap<>();
    private static final Set<UUID> FLIGHT_GRANTED = new HashSet<>();

    public static PowerData data(ServerPlayer player) {
        return player.getAttachedOrCreate(DATA);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server ->
                server.getPlayerList().getPlayers().forEach(PowerManager::tick));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            LAST_SENT.remove(player.getUUID());
            HeroKit kit = KitRegistry.get(data(player).active);
            if (kit != null) kit.onEquip(player);
            syncFlightFor(player, true);
            syncDoomArmor(player);
            broadcastHeroSuit(player, data(player).active);
            sendAllHeroSuitsTo(player);
            BeamManager.sendAllActiveTo(player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.getPlayer();
            BeamManager.stopAll(player);
            HeroKit kit = KitRegistry.get(data(player).active);
            if (kit != null) kit.onRemove(player);
            disableFlight(player);
            broadcastHeroSuit(player, null);
            SyncSkinVariantS2C.broadcast(player, "");
            LAST_SENT.remove(player.getUUID());
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            BeamManager.stopAll(oldPlayer);
            PowerData d = data(newPlayer);
            HeroKit kit = KitRegistry.get(d.active);
            if (kit != null) kit.onRemove(oldPlayer);
            disableFlight(oldPlayer);
            broadcastHeroSuit(oldPlayer, null);
            SyncSkinVariantS2C.broadcast(oldPlayer, "");
            if (!alive) { // a real death, not returning from the End
                d.energy = PowerData.MAX;
                d.instability = 0;
                d.cooldowns.clear();
            }
            LAST_SENT.remove(newPlayer.getUUID());
            if (kit != null) kit.onEquip(newPlayer);
            syncFlightFor(newPlayer, true);
            syncDoomArmor(newPlayer);
            broadcastHeroSuit(newPlayer, d.active);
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

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide() && player instanceof ServerPlayer sp && entity instanceof LivingEntity target) {
                if (target instanceof com.example.doomsday.entity.CityCivilianEntity) {
                    com.example.doomsday.world.WorldEventManager.onCivilianAttacked(sp);
                }
                HeroKit kit = KitRegistry.get(data(sp).active);
                if (kit instanceof SpiderManKit spider) {
                    spider.onMeleeAttack(sp, target);
                }
            }
            return InteractionResult.PASS;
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
        Identifier previous = d.active;
        BeamManager.stopAll(player);
        HeroKit old = KitRegistry.get(d.active);
        if (old != null) old.onRemove(player);
        d.active = id;
        HeroKit next = KitRegistry.get(id);
        if (next != null) next.onEquip(player);
        syncDoomArmor(player);
        syncFlightFor(player, true);
        broadcastHeroSuit(player, id);
        if ((previous == null ? id != null : !previous.equals(id))) {
            playSuitUpTransition(player, id);
        }
        syncNow(player, d);
    }

    private static void playSuitUpTransition(ServerPlayer player, Identifier kitId) {
        ServerLevel level = player.level();
        Vec3 pos = player.position();
        int accent = kitAccentColor(kitId);
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, pos.add(0, 0.25, 0),
                3.8F, accent, 14, 0.16F);
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, pos.add(0, 1.05, 0),
                2.6F, 0xFFFFFFFF, 10, 0.0F);
        if (kitId != null) {
            level.playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.9F, 1.15F);
            level.playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7F, 1.35F);
        } else {
            level.playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.65F, 1.25F);
        }
    }

    private static int kitAccentColor(Identifier id) {
        if (id == null) return 0xFFAAAAAA;
        return switch (id.getPath()) {
            case "thor" -> 0xFF55C8FF;
            case "doom" -> 0xFF32FF72;
            case "iron_man" -> 0xFF42E8FF;
            case "captain_america" -> 0xFF4A90FF;
            case "human_torch" -> 0xFFFF6E1A;
            case "invisible_woman" -> 0xFF9AF2FF;
            case "mr_fantastic" -> 0xFF4B9EFF;
            case "the_thing" -> 0xFFFF962B;
            case "spider_man" -> 0xFFE62429;
            case "scarlet_witch" -> 0xFFFF1F4B;
            default -> 0xFFFFFFFF;
        };
    }

    private static void broadcastHeroSuit(ServerPlayer target, Identifier activeKit) {
        if (target.level().getServer() == null) return;
        SyncHeroSuitS2C pkt = new SyncHeroSuitS2C(target.getId(), Optional.ofNullable(activeKit));
        for (ServerPlayer viewer : target.level().getServer().getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(viewer, SyncHeroSuitS2C.TYPE)) {
                ServerPlayNetworking.send(viewer, pkt);
            }
        }
    }

    private static void sendAllHeroSuitsTo(ServerPlayer viewer) {
        if (viewer.level().getServer() == null || !ServerPlayNetworking.canSend(viewer, SyncHeroSuitS2C.TYPE)) return;
        for (ServerPlayer other : viewer.level().getServer().getPlayerList().getPlayers()) {
            Identifier kit = data(other).active;
            if (kit != null) {
                ServerPlayNetworking.send(viewer, new SyncHeroSuitS2C(other.getId(), Optional.of(kit)));
            }
        }
    }

    public static boolean shouldGrantFlight(ServerPlayer player) {
        if (!player.isAlive()) return false;
        Identifier active = data(player).active;
        if (ThorKit.ID.equals(active) || DoomKit.ID.equals(active)
                || HumanTorchKit.ID.equals(active) || IronManKit.ID.equals(active)
                || ScarletWitchKit.ID.equals(active)) return true;
        if (isWearingDoomArmor(player)) return true;
        return player.getMainHandItem().is(ModItems.STORMBREAKER_SHARD)
                || player.getOffhandItem().is(ModItems.STORMBREAKER_SHARD)
                || player.getMainHandItem().is(ModItems.SOLAR_FLARE)
                || player.getOffhandItem().is(ModItems.SOLAR_FLARE)
                || player.getMainHandItem().is(ModItems.NANOTECH_NODE)
                || player.getOffhandItem().is(ModItems.NANOTECH_NODE)
                || player.getMainHandItem().is(ModItems.CHAOS_PRISM)
                || player.getOffhandItem().is(ModItems.CHAOS_PRISM);
    }

    public static boolean isWearingDoomArmor(ServerPlayer player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(ModItems.LATVERIAN_MASK) && !isSummonedDoomPiece(head)) return true;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
        return (chest.is(ModItems.DOOM_CHESTPLATE) && !isSummonedDoomPiece(chest))
                || (legs.is(ModItems.DOOM_LEGGINGS) && !isSummonedDoomPiece(legs))
                || (feet.is(ModItems.DOOM_BOOTS) && !isSummonedDoomPiece(feet));
    }

    private static boolean isSummonedDoomPiece(ItemStack stack) {
        return !stack.isEmpty() && Boolean.TRUE.equals(stack.get(ModItems.DOOM_SUMMONED));
    }

    /** Clears legacy auto-equipped Doom armor pieces so they never cover up real 64x64 player skins. */
    public static void syncDoomArmor(ServerPlayer player) {
        if (!player.isAlive()) return;
        clearSummonedSlot(player, EquipmentSlot.HEAD);
        clearSummonedSlot(player, EquipmentSlot.CHEST);
        clearSummonedSlot(player, EquipmentSlot.LEGS);
        clearSummonedSlot(player, EquipmentSlot.FEET);
    }

    private static void clearSummonedSlot(ServerPlayer player, EquipmentSlot slot) {
        if (isSummonedDoomPiece(player.getItemBySlot(slot))) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    public static void syncFlightFor(ServerPlayer player) {
        syncFlightFor(player, false);
    }

    public static void syncFlightFor(ServerPlayer player, boolean forceSendPacket) {
        UUID uuid = player.getUUID();
        if (player.isCreative() || player.isSpectator()) {
            FLIGHT_GRANTED.remove(uuid);
            return;
        }
        if (shouldGrantFlight(player)) {
            boolean wasMayfly = player.getAbilities().mayfly;
            player.getAbilities().mayfly = true;
            FLIGHT_GRANTED.add(uuid);
            // Force periodic re-sync every 20 ticks (1s) so client never drifts out of sync
            if (!wasMayfly || forceSendPacket || player.tickCount % 20 == 0) {
                player.onUpdateAbilities();
            }
        } else {
            disableFlight(player);
        }
    }

    public static void disableFlight(ServerPlayer player) {
        if (!FLIGHT_GRANTED.remove(player.getUUID())) return;
        if (player.isCreative() || player.isSpectator()) return;
        if (player.getAbilities().mayfly || player.getAbilities().flying) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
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
        if (ability.cooldownTicks() > 0) {
            d.cooldowns.put(ability.id(), ability.cooldownTicks());
        }
        d.instability = Math.min(PowerData.MAX, d.instability + ability.instabilityGain());
        if (d.instability >= PowerData.MAX) backlash(player, d);
        syncNow(player, d);
    }

    private static void backlash(ServerPlayer player, PowerData d) {
        ServerLevel level = player.level();
        Vec3 pos = player.position();
        SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, pos.add(0, 26, 0), pos,
                0.38F, 0xFFAA55FF, 12, 0.45F, -1);
        SpawnVfxS2C.broadcastPoint(level, VfxType.LIGHTNING_RING, pos.add(0, 0.15, 0),
                4.2F, 0xFFAA55FF, 12, 0.0F);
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
        int shardBonus = com.example.doomsday.world.WorldEventManager.bonusEnergyRegen(player);
        if (shardBonus > 0 && d.energy < PowerData.MAX) {
            int interval = shardBonus >= 2 ? 6 : 12;
            if (player.tickCount % interval == 0) {
                d.energy = Math.min(PowerData.MAX, d.energy + 1);
            }
        }
        if (player.tickCount % 10 == 0 && d.instability > 0) d.instability--;       // 2 per second

        HeroKit kit = KitRegistry.get(d.active);
        if (kit != null) kit.tick(player);
        BeamManager.tick(player);

        syncDoomArmor(player);
        syncFlightFor(player, false);
        if (player.getAbilities().flying && player.tickCount % 2 == 0) {
            spawnFlightParticles(player, d.active);
        }

        if (player.tickCount % 2 == 0) {
            syncNow(player, d);
        }
    }

    private static void spawnFlightParticles(ServerPlayer player, Identifier active) {
        boolean ironVisual = IronManKit.ID.equals(active)
                || player.getMainHandItem().is(ModItems.NANOTECH_NODE)
                || player.getOffhandItem().is(ModItems.NANOTECH_NODE);
        boolean torchVisual = HumanTorchKit.ID.equals(active)
                || player.getMainHandItem().is(ModItems.SOLAR_FLARE)
                || player.getOffhandItem().is(ModItems.SOLAR_FLARE);
        boolean doomVisual = DoomKit.ID.equals(active) || isWearingDoomArmor(player);
        boolean scarletVisual = ScarletWitchKit.ID.equals(active)
                || player.getMainHandItem().is(ModItems.CHAOS_PRISM)
                || player.getOffhandItem().is(ModItems.CHAOS_PRISM);
        boolean thorVisual = ThorKit.ID.equals(active)
                || player.getMainHandItem().is(ModItems.STORMBREAKER_SHARD)
                || player.getOffhandItem().is(ModItems.STORMBREAKER_SHARD);
        if (!ironVisual && !torchVisual && !doomVisual && !scarletVisual && !thorVisual) return;

        ServerLevel level = player.level();
        double x = player.getX();
        double y = player.getY() + 0.1;
        double z = player.getZ();
        double yawRad = Math.toRadians(player.getYRot());
        double rightX = -Math.cos(yawRad) * 0.42;
        double rightZ = -Math.sin(yawRad) * 0.42;
        double horizSpeed = Math.hypot(player.getX() - player.xo, player.getZ() - player.zo);
        boolean fast = horizSpeed > 0.22;

        if (ironVisual) {
            // Boot thrusters
            level.sendParticles(ParticleTypes.FLAME, x + rightX * 0.45, y, z + rightZ * 0.45, fast ? 3 : 2, 0.08, 0.06, 0.08, 0.02);
            level.sendParticles(ParticleTypes.FLAME, x - rightX * 0.45, y, z - rightZ * 0.45, fast ? 3 : 2, 0.08, 0.06, 0.08, 0.02);
            // Hand repulsor stabilizers
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x + rightX, y + 0.85, z + rightZ, fast ? 2 : 1, 0.05, 0.05, 0.05, 0.01);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x - rightX, y + 0.85, z - rightZ, fast ? 2 : 1, 0.05, 0.05, 0.05, 0.01);
            level.sendParticles(ParticleTypes.CLOUD, x, y - 0.1, z, fast ? 3 : 2, 0.22, 0.06, 0.22, 0.01);
        } else if (torchVisual) {
            level.sendParticles(ParticleTypes.FLAME, x, y, z, fast ? 6 : 4, 0.28, 0.12, 0.28, 0.04);
            level.sendParticles(ParticleTypes.FLAME, x + rightX, y + 0.9, z + rightZ, fast ? 3 : 1, 0.1, 0.08, 0.1, 0.02);
            level.sendParticles(ParticleTypes.FLAME, x - rightX, y + 0.9, z - rightZ, fast ? 3 : 1, 0.1, 0.08, 0.1, 0.02);
            if (player.tickCount % 4 == 0) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.15, z, 2, 0.22, 0.1, 0.22, 0.03);
            }
        } else if (scarletVisual) {
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, x, y, z, fast ? 6 : 4, 0.30, 0.12, 0.30, 0.02);
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, x + rightX, y + 0.9, z + rightZ, fast ? 2 : 1, 0.08, 0.08, 0.08, 0.01);
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, x - rightX, y + 0.9, z - rightZ, fast ? 2 : 1, 0.08, 0.08, 0.08, 0.01);
            if (player.tickCount % 4 == 0) {
                level.sendParticles(ParticleTypes.WITCH, x, y + 0.15, z, 2, 0.22, 0.1, 0.22, 0.02);
            }
        } else if (doomVisual) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y - 0.05, z, fast ? 3 : 2, 0.28, 0.08, 0.28, 0.02);
            if (player.tickCount % 4 == 0) {
                level.sendParticles(ParticleTypes.WITCH, x, y + 0.05, z, 2, 0.22, 0.1, 0.22, 0.02);
            }
        } else {
            // Thor electric sparks arcing around body while flying
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 0.5, z, fast ? 6 : 3, 0.36, 0.42, 0.36, 0.09);
            if (fast && player.tickCount % 4 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, x, y + 0.2, z, 1, 0.25, 0.12, 0.25, 0.01);
            }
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
