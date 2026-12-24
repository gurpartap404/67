package com.example.doomsday.kit;

import com.example.doomsday.DoomsdayHeroes;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Iron Man kit (Nanotech Node):
 *   Passives: Creative-style flight with thruster trails, +12 Armor, +0.5 Knockback Resistance.
 *   R — Repulsor Shot: Zero-cooldown rapid-fire energy bolts (25 dmg) — hold R to fire.
 *   G — Jetpack Thrusters: High-speed directional boost with exhaust knockback on takeoff.
 *   V — Micro-Missiles: Volley of 5 fast explosive rockets fanning toward crosshair (30 AoE dmg each).
 *   C — Unibeam: Piercing 50-block chest beam (85 magic dmg + heavy knockback).
 */
public class IronManKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("iron_man");
    private static final Identifier ARMOR_ID = DoomsdayHeroes.id("iron_man_armor");
    private static final Identifier KB_RES_ID = DoomsdayHeroes.id("iron_man_kb_res");

    private final Ability primary = new RepulsorShot();
    private final Ability secondary = new JetpackThrusters();
    private final Ability tertiary = new MicroMissiles();
    private final Ability quaternary = new Unibeam();

    private final Map<UUID, MissileVolley> volleys = new HashMap<>();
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
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.addOrReplacePermanentModifier(new AttributeModifier(ARMOR_ID, 12.0, AttributeModifier.Operation.ADD_VALUE));
        }
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.addOrReplacePermanentModifier(new AttributeModifier(KB_RES_ID, 0.5, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onRemove(ServerPlayer player) {
        UUID uuid = player.getUUID();
        volleys.remove(uuid);
        fallGraceTicks.remove(uuid);
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(ARMOR_ID);
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) kb.removeModifier(KB_RES_ID);
    }

    @Override
    public void tick(ServerPlayer player) {
        UUID uuid = player.getUUID();
        ServerLevel level = player.level();

        Integer grace = fallGraceTicks.get(uuid);
        if (grace != null) {
            player.resetFallDistance();
            if (grace <= 1) fallGraceTicks.remove(uuid);
            else fallGraceTicks.put(uuid, grace - 1);
        }

        MissileVolley volley = volleys.get(uuid);
        if (volley != null) {
            if (volley.ticks % 2 == 0 && volley.fired < 5) {
                fireMicroMissile(player, level, volley.fired, volley.power);
                volley.fired++;
            }
            volley.ticks++;
            if (volley.fired >= 5) volleys.remove(uuid);
        }
    }

    private static void fireMicroMissile(ServerPlayer player, ServerLevel level, int index, float power) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0E-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        Vec3 up = right.cross(look).normalize();

        double[] hSpread = {-0.14, -0.07, 0.0, 0.07, 0.14};
        double[] vSpread = {0.03, -0.02, 0.05, -0.02, 0.03};
        Vec3 dir = look.add(right.scale(hSpread[index % 5])).add(up.scale(vSpread[index % 5])).normalize();
        Vec3 maxEnd = eye.add(dir.scale(52.0));

        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player, eye.add(dir.scale(0.6)), traceEnd,
                new AABB(eye, traceEnd).inflate(1.2),
                e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                eye.distanceToSqr(traceEnd));
        Vec3 impact = entityHit != null ? entityHit.getEntity().position().add(0, 0.65, 0) : traceEnd;

        spawnTrail(level, eye.add(dir.scale(0.9)), impact, true);
        level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 3, 0.7, 0.5, 0.7, 0.0);
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 18, 0.9, 0.6, 0.9, 0.14);
        level.sendParticles(ParticleTypes.CLOUD, impact.x, impact.y, impact.z, 10, 0.8, 0.5, 0.8, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.75F, 1.1F + index * 0.06F);
        level.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 1.05F);

        float damage = 30.0F * power;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(impact, impact).inflate(4.2), e -> e != player && e.isAlive())) {
            hurtMagic(level, victim, player, damage);
            knockbackFrom(victim, impact, 1.0, 0.35);
        }
    }

    private static void spawnTrail(ServerLevel level, Vec3 from, Vec3 to, boolean missile) {
        if (missile) {
            SpawnVfxS2C.broadcast(level, VfxType.MISSILE_RIBBON, from, to,
                    0.12F, 0xFFFF7A1E, 14, 0.16F, -1);
            SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, to,
                    3.2F, 0xFFFF6A18, 12, 0.0F);
        } else {
            SpawnVfxS2C.broadcast(level, VfxType.PLASMA_BEAM, from, to,
                    0.14F, 0xFF4CE8FF, 5, 0.04F, -1);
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

    private static final class MissileVolley {
        final float power;
        int ticks = 0;
        int fired = 0;

        MissileVolley(float power) {
            this.power = power;
        }
    }

    /** R — Repulsor Shot: zero-cooldown rapid-fire cyan/white energy bolts (25 dmg). */
    private static class RepulsorShot implements Ability {
        private static final double RANGE = 55.0;

        public Identifier id() { return DoomsdayHeroes.id("iron_repulsor"); }
        public int cooldownTicks() { return 0; }
        public int energyCost() { return 0; }
        public int instabilityGain() { return 0; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 maxEnd = eye.add(look.scale(RANGE));

            BlockHitResult blockHit = level.clip(new ClipContext(
                    eye, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

            EntityHitResult entity = ProjectileUtil.getEntityHitResult(
                    player, eye.add(look.scale(0.6)), traceEnd,
                    new AABB(eye, traceEnd).inflate(1.1),
                    e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    eye.distanceToSqr(traceEnd));
            Vec3 impact = entity != null ? entity.getEntity().position().add(0, 0.7, 0) : traceEnd;

            spawnTrail(level, eye.add(look.scale(0.9)), impact, false);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z, 10, 0.4, 0.35, 0.4, 0.14);
            level.sendParticles(ParticleTypes.END_ROD, impact.x, impact.y, impact.z, 4, 0.25, 0.25, 0.25, 0.05);
            if (player.tickCount % 4 == 0) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.45F, 1.9F);
            }

            LivingEntity direct = entity != null && entity.getEntity() instanceof LivingEntity le && le != player ? le : null;
            if (direct != null && direct.isAlive()) {
                hurtMagic(level, direct, player, 25.0F * power);
                knockbackFrom(direct, eye, 0.65, 0.2);
            }
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(impact, impact).inflate(2.5), e -> e != player && e != direct && e.isAlive())) {
                hurtMagic(level, victim, player, 12.0F * power);
                knockbackFrom(victim, impact, 0.45, 0.15);
            }
            return true;
        }
    }

    /** G — Jetpack Thrusters: high-speed directional boost with exhaust burst & takeoff knockback. */
    private class JetpackThrusters implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("iron_thrusters"); }
        public int cooldownTicks() { return 55; }
        public int energyCost() { return 20; }
        public int instabilityGain() { return 12; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 origin = player.position();
            Vec3 look = player.getLookAngle().normalize();

            player.setDeltaMovement(look.x * 1.95, Math.max(0.5, look.y * 1.45 + 0.35), look.z * 1.95);
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.resetFallDistance();
            fallGraceTicks.put(player.getUUID(), 60);

            SpawnVfxS2C.broadcast(level, VfxType.THRUSTER_FLARE, origin.add(0, 0.35, 0),
                    origin.add(0, 0.35, 0).subtract(look.scale(2.8)), 2.2F, 0xFFFF8A20, 10, 0.20F, -1);
            SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, origin.add(0, 0.25, 0),
                    4.2F, 0xFF9EE8FF, 10, 0.0F);
            level.sendParticles(ParticleTypes.FLAME, origin.x, origin.y + 0.2, origin.z, 18, 0.6, 0.3, 0.6, 0.14);
            level.sendParticles(ParticleTypes.CLOUD, origin.x, origin.y + 0.2, origin.z, 12, 0.7, 0.3, 0.7, 0.06);
            level.playSound(null, origin.x, origin.y, origin.z,
                    SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.85F);

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(origin, origin).inflate(4.5), e -> e != player && e.isAlive())) {
                hurtMagic(level, victim, player, 20.0F * power);
                knockbackFrom(victim, origin, 1.35, 0.55);
            }
            return true;
        }
    }

    /** V — Micro-Missiles: volley of 5 fast explosive rockets fanning toward crosshair. */
    private class MicroMissiles implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("iron_missiles"); }
        public int cooldownTicks() { return 120; }
        public int energyCost() { return 30; }
        public int instabilityGain() { return 20; }

        public boolean activate(ServerPlayer player, float power) {
            volleys.put(player.getUUID(), new MissileVolley(power));
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.missiles_active"), true);
            return true;
        }
    }

    /** C — Unibeam: piercing 50-block chest beam hitting every enemy in a line for 85 magic damage. */
    private static class Unibeam implements Ability {
        private static final double RANGE = 50.0;

        public Identifier id() { return DoomsdayHeroes.id("iron_unibeam"); }
        public int cooldownTicks() { return 240; }
        public int energyCost() { return 45; }
        public int instabilityGain() { return 30; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 chest = player.position().add(0, player.getBbHeight() * 0.65, 0);
            Vec3 look = player.getLookAngle().normalize();
            Vec3 end = chest.add(look.scale(RANGE));

            SpawnVfxS2C.broadcast(level, VfxType.PLASMA_BEAM, chest.add(look.scale(0.8)), end,
                    0.50F, 0xFF42E8FF, 16, 0.68F, -1);
            SpawnVfxS2C.broadcast(level, VfxType.KINETIC_RING, chest.add(look.scale(1.6)), end,
                    4.2F, 0xFFB8F6FF, 12, 0.0F, -1);

            int steps = (int) (RANGE * 2);
            Set<UUID> hit = new HashSet<>();
            float damage = 85.0F * power;

            for (int i = 1; i <= steps; i++) {
                Vec3 pt = chest.add(look.scale(i * 0.5));
                if (i % 10 == 0) {
                    level.sendParticles(ParticleTypes.EXPLOSION, pt.x, pt.y, pt.z, 1, 0.3, 0.3, 0.3, 0.0);
                }
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(pt, pt).inflate(2.2), e -> e != player && e.isAlive())) {
                    if (hit.add(victim.getUUID())) {
                        hurtMagic(level, victim, player, damage);
                        victim.setDeltaMovement(look.scale(1.8).add(0, 0.55, 0));
                        victim.hurtMarked = true;
                    }
                }
            }

            level.playSound(null, chest.x, chest.y, chest.z,
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.25F);
            level.playSound(null, chest.x, chest.y, chest.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.75F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.unibeam_active"), true);
            return true;
        }
    }
}
