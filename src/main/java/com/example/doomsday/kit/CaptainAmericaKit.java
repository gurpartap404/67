package com.example.doomsday.kit;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.entity.ThrownVibraniumShield;
import com.example.doomsday.item.ModItems;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import com.example.doomsday.power.Ability;
import com.example.doomsday.power.AbilitySlot;
import com.example.doomsday.power.HeroKit;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Captain America kit (Super Soldier Serum):
 *   Passives: Speed II, Jump Boost II, Strength I, +10 Max Health.
 *   R — Shield Bash: High-speed forward dash slamming enemies (35 dmg).
 *   G — Ricochet Throw: Bouncing shield wave chaining up to 4 enemies (30 dmg each).
 *   V — Shockwave Leap: High jump + ground slam (50 AoE dmg, launches mobs skyward).
 *   C — Soldier's Rally: 12s Speed III, Strength III, Resistance III, Regeneration II, Absorption IV.
 */
public class CaptainAmericaKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("captain_america");
    private static final Identifier MAX_HP_ID = DoomsdayHeroes.id("cap_max_health");

    private final Ability primary = new ShieldBash();
    private final Ability secondary = new RicochetThrow();
    private final Ability tertiary = new ShockwaveLeap();
    private final Ability quaternary = new SoldiersRally();

    private final Map<UUID, BashState> dashes = new HashMap<>();
    private final Map<UUID, LeapState> leaps = new HashMap<>();
    private final Map<UUID, Integer> fallGraceTicks = new HashMap<>();

    @Override public Identifier id() { return ID; }

    @Override
    public Ability ability(AbilitySlot slot) {
        return switch (slot) {
            case PRIMARY -> primary;
            case SECONDARY -> secondary;
            case TERTIARY -> tertiary;
            case QUATERNARY -> quaternary;
        };
    }

    @Override
    public void onEquip(ServerPlayer player) {
        AttributeInstance maxHp = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.addOrReplacePermanentModifier(new AttributeModifier(MAX_HP_ID, 10.0, AttributeModifier.Operation.ADD_VALUE));
        }
        if (!hasVibraniumShield(player)) {
            ItemStack shield = new ItemStack(ModItems.VIBRANIUM_SHIELD);
            if (!player.getInventory().add(shield)) {
                player.drop(shield, false);
            }
        }
    }

    private static boolean hasVibraniumShield(ServerPlayer player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.VIBRANIUM_SHIELD)) return true;
        }
        return player.getOffhandItem().is(ModItems.VIBRANIUM_SHIELD);
    }

    @Override
    public void onRemove(ServerPlayer player) {
        UUID uuid = player.getUUID();
        dashes.remove(uuid);
        leaps.remove(uuid);
        fallGraceTicks.remove(uuid);
        AttributeInstance maxHp = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.removeModifier(MAX_HP_ID);
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    @Override
    public void tick(ServerPlayer player) {
        UUID uuid = player.getUUID();
        ServerLevel level = player.level();

        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, true, false, true));       // Speed II
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 60, 1, true, false, true));  // Jump Boost II
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 0, true, false, true));    // Strength I
        }

        Integer grace = fallGraceTicks.get(uuid);
        if (grace != null) {
            player.resetFallDistance();
            if (grace <= 1) fallGraceTicks.remove(uuid);
            else fallGraceTicks.put(uuid, grace - 1);
        }

        BashState bash = dashes.get(uuid);
        if (bash != null) {
            bash.ticks++;
            player.resetFallDistance();
            Vec3 pos = player.position();
            level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.6, pos.z, 4, 0.35, 0.35, 0.35, 0.03);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 0.9, pos.z, 3, 0.3, 0.3, 0.3, 0.08);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(1.6), e -> e != player && e.isAlive())) {
                if (bash.hitIds.add(victim.getUUID())) {
                    hurtMagic(level, victim, player, 35.0F * bash.power);
                    victim.setDeltaMovement(bash.forward.scale(1.55).add(0, 0.55, 0));
                    victim.hurtMarked = true;
                    level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                            SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.95F, 1.05F);
                }
            }
            if (bash.ticks >= 10) dashes.remove(uuid);
        }

        LeapState leap = leaps.get(uuid);
        if (leap != null) {
            leap.ticks++;
            player.resetFallDistance();
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 2, 0.3, 0.1, 0.3, 0.02);
            if ((leap.ticks >= 6 && player.onGround()) || leap.ticks >= 45) {
                leaps.remove(uuid);
                detonateSlam(player, level, leap.power);
                fallGraceTicks.put(uuid, 18);
            }
        }
    }

    private static void detonateSlam(ServerPlayer player, ServerLevel level, float power) {
        Vec3 center = player.position();
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, center.add(0, 0.2, 0),
                6.8F, 0xFF8CD8FF, 14, 0.42F);
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, center.add(0, 0.5, 0),
                4.5F, 0xFFFFFFFF, 10, 0.0F);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.3, center.z, 5, 2.0, 0.4, 2.0, 0.0);
        level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.3, center.z, 18, 2.8, 0.4, 2.8, 0.10);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0F, 0.78F);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 0.95F);

        float damage = 50.0F * power;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(6.5), e -> e != player && e.isAlive())) {
            hurtMagic(level, victim, player, damage);
            knockbackFrom(victim, center, 1.5, 1.05);
        }
    }

    private static void hurtMagic(ServerLevel level, LivingEntity victim, ServerPlayer caster, float damage) {
        victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), damage);
    }

    private static void knockbackFrom(LivingEntity victim, Vec3 origin, double strength, double upward) {
        Vec3 away = victim.position().subtract(origin);
        Vec3 flat = new Vec3(away.x, 0, away.z);
        Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(0, 0, 1);
        victim.setDeltaMovement(dir.scale(strength).add(0, upward, 0));
        victim.hurtMarked = true;
    }

    private static final class BashState {
        final Vec3 forward;
        final float power;
        final Set<UUID> hitIds = new HashSet<>();
        int ticks = 0;

        BashState(Vec3 forward, float power) {
            this.forward = forward;
            this.power = power;
        }
    }

    private static final class LeapState {
        final float power;
        int ticks = 0;

        LeapState(float power) {
            this.power = power;
        }
    }

    /** R — Shield Bash: high-speed forward dash slamming enemies for 35 damage. */
    private class ShieldBash implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("cap_shield_bash"); }
        public int cooldownTicks() { return 45; }
        public int energyCost() { return 18; }
        public int instabilityGain() { return 10; }

        public boolean activate(ServerPlayer player, float power) {
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            Vec3 forward = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(0, 0, 1);

            player.setDeltaMovement(forward.scale(2.1).add(0, 0.2, 0));
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.resetFallDistance();
            fallGraceTicks.put(player.getUUID(), 30);
            dashes.put(player.getUUID(), new BashState(forward, power));

            Vec3 c = player.position().add(0, 1.0, 0);
            SpawnVfxS2C.broadcast(player.level(), VfxType.KINETIC_RING, c, c.add(forward.scale(2.5)),
                    2.4F, 0xFF7AD0FF, 11, 0.14F, -1);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.15F);
            return true;
        }
    }

    /** G — Ricochet Throw: throws a physical Vibranium Shield that bounces off walls & up to 5 enemies and returns. */
    private static class RicochetThrow implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("cap_ricochet"); }
        public int cooldownTicks() { return 50; }
        public int energyCost() { return 20; }
        public int instabilityGain() { return 12; }

        public boolean activate(ServerPlayer player, float power) {
            ItemStack shield = player.getMainHandItem().is(ModItems.VIBRANIUM_SHIELD)
                    ? player.getMainHandItem()
                    : new ItemStack(ModItems.VIBRANIUM_SHIELD);
            ThrownVibraniumShield.launchFrom(player, shield);
            return true;
        }
    }

    /** V — Shockwave Leap: high jump + ground slam dealing 50 AoE damage and launching mobs skyward. */
    private class ShockwaveLeap implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("cap_leap"); }
        public int cooldownTicks() { return 90; }
        public int energyCost() { return 26; }
        public int instabilityGain() { return 16; }

        public boolean activate(ServerPlayer player, float power) {
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            Vec3 forward = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : Vec3.ZERO;

            player.setDeltaMovement(forward.x * 0.75, 1.25, forward.z * 0.75);
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.resetFallDistance();

            leaps.put(player.getUUID(), new LeapState(power));
            fallGraceTicks.put(player.getUUID(), 80);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9F, 0.8F);
            return true;
        }
    }

    /** C — Soldier's Rally: 12s Speed III, Strength III, Resistance III, Regeneration II, Absorption IV. */
    private static class SoldiersRally implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("cap_rally"); }
        public int cooldownTicks() { return 280; }
        public int energyCost() { return 40; }
        public int instabilityGain() { return 22; }

        public boolean activate(ServerPlayer player, float power) {
            int dur = 240; // 12 seconds
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, dur, 2));        // Speed III
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, dur, 2));     // Strength III
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, dur, 2));   // Resistance III
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur, 1)); // Regeneration II
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, dur, 3));   // Absorption IV

            ServerLevel level = player.level();
            Vec3 c = player.position().add(0, 0.6, 0);
            for (int i = 0; i < 24; i++) {
                double a = (Math.PI * 2.0 * i) / 24.0;
                level.sendParticles(ParticleTypes.END_ROD, c.x + Math.cos(a) * 2.2, c.y, c.z + Math.sin(a) * 2.2, 1, 0, 0.15, 0, 0.02);
            }
            level.playSound(null, c.x, c.y, c.z,
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.2F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.rally_active"), true);
            return true;
        }
    }
}
