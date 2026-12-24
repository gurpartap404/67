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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HumanTorchKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("human_torch");

    private final Map<UUID, DashState> dashes = new HashMap<>();
    private final Map<UUID, Integer> solarShieldTicks = new HashMap<>();

    private final Ability primary = new FireballBurst();
    private final Ability secondary = new FlameDash();
    private final Ability tertiary = new SolarShield();
    private final Ability quaternary = new Supernova();

    @Override
    public Identifier id() { return ID; }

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
    public void onRemove(ServerPlayer player) {
        UUID uuid = player.getUUID();
        dashes.remove(uuid);
        solarShieldTicks.remove(uuid);
    }

    @Override
    public boolean allowDamage(ServerPlayer player, DamageSource source, float amount) {
        // Full Fire/Lava immunity + invulnerable during Flame Dash
        if (source.is(DamageTypeTags.IS_FIRE)) return false;
        return !dashes.containsKey(player.getUUID());
    }

    @Override
    public void afterDamage(ServerPlayer player, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
        if (!solarShieldTicks.containsKey(player.getUUID())) return;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == player || !attacker.isAlive()) return;
        ServerLevel level = player.level();
        hurtMagicIgnoreInvuln(level, attacker, player, 15.0F);
        attacker.setRemainingFireTicks(Math.max(attacker.getRemainingFireTicks(), 120));
        knockbackFrom(attacker, player.position(), 1.45, 0.5);
        level.sendParticles(ParticleTypes.FLAME, attacker.getX(), attacker.getY() + 1.0, attacker.getZ(), 14, 0.4, 0.5, 0.4, 0.12);
    }

    @Override
    public void tick(ServerPlayer player) {
        if (player.getRemainingFireTicks() > 0) {
            player.setRemainingFireTicks(0);
        }

        UUID uuid = player.getUUID();
        ServerLevel level = player.level();

        DashState dash = dashes.get(uuid);
        if (dash != null) {
            dash.remainingTicks--;
            player.setDeltaMovement(dash.velocity);
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.resetFallDistance();

            level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.8, player.getZ(), 14, 0.5, 0.5, 0.5, 0.1);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.8, player.getZ(), 4, 0.4, 0.4, 0.4, 0.06);

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(2.2), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, 24.0F * dash.power);
                victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), 120));
                knockbackFrom(victim, player.position(), 1.3, 0.55);
            }
            if (dash.remainingTicks <= 0) dashes.remove(uuid);
        }

        Integer shield = solarShieldTicks.get(uuid);
        if (shield != null) {
            if (shield % 5 == 0) {
                spawnFireRing(level, player.position().add(0, 0.9, 0), 2.4, 18);
            }
            if (shield % 10 == 0) {
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(player.position(), player.position()).inflate(4.0), e -> e != player && e.isAlive())) {
                    hurtMagicIgnoreInvuln(level, victim, player, 15.0F);
                    victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), 100));
                    knockbackFrom(victim, player.position(), 1.3, 0.45);
                }
            }
            if (shield <= 1) solarShieldTicks.remove(uuid);
            else solarShieldTicks.put(uuid, shield - 1);
        }
    }

    private static void spawnFireRing(ServerLevel level, Vec3 center, double radius, int points) {
        SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_RING, center,
                (float) radius, 0xFFFF6E1A, 12, 0.0F);
    }

    private static void spawnFireTrail(ServerLevel level, Vec3 from, Vec3 to) {
        SpawnVfxS2C.broadcast(level, VfxType.MISSILE_RIBBON, from, to,
                0.18F, 0xFFFF6215, 11, 0.14F, -1);
    }

    private static void hurtMagicIgnoreInvuln(ServerLevel level, LivingEntity victim, ServerPlayer caster, float damage) {
        int saved = victim.invulnerableTime;
        victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), damage);
        victim.invulnerableTime = Math.max(saved, victim.invulnerableTime);
    }

    private static void knockbackFrom(LivingEntity victim, Vec3 origin, double horizontal, double vertical) {
        Vec3 diff = victim.position().subtract(origin);
        Vec3 flat = new Vec3(diff.x, 0, diff.z);
        Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
        victim.setDeltaMovement(dir.x * horizontal, Math.max(victim.getDeltaMovement().y, vertical), dir.z * horizontal);
        victim.hurtMarked = true;
        if (victim instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        }
    }

    private static final class DashState {
        int remainingTicks;
        final Vec3 velocity;
        final float power;

        DashState(int remainingTicks, Vec3 velocity, float power) {
            this.remainingTicks = remainingTicks;
            this.velocity = velocity;
            this.power = power;
        }
    }

    /** R — Fireball Burst: fast explosive fireball dealing 35 impact + AoE fire damage. */
    private static class FireballBurst implements Ability {
        private static final double RANGE = 48.0, RADIUS = 4.5;

        public Identifier id() { return DoomsdayHeroes.id("torch_fireball"); }
        public int cooldownTicks() { return 25; }
        public int energyCost() { return 18; }
        public int instabilityGain() { return 16; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 maxEnd = eye.add(look.scale(RANGE));

            BlockHitResult blockHit = level.clip(new ClipContext(
                    eye, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    player, eye.add(look.scale(0.6)), traceEnd,
                    new AABB(eye, traceEnd).inflate(1.3),
                    e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    eye.distanceToSqr(traceEnd));
            Vec3 impact = entityHit != null ? entityHit.getEntity().position().add(0, 0.7, 0) : traceEnd;

            spawnFireTrail(level, eye.add(look.scale(0.8)), impact);
            SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, impact,
                    (float) RADIUS, 0xFFFF6E1A, 14, 0.28F);
            level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 4, 0.7, 0.5, 0.7, 0.0);
            level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 22, 1.4, 0.9, 1.4, 0.14);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.9F, 0.95F);
            level.playSound(null, impact.x, impact.y, impact.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85F, 1.1F);

            float damage = 35.0F * power;
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(impact, impact).inflate(RADIUS), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, damage);
                victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), 120));
                knockbackFrom(victim, impact, 1.25, 0.52);
            }
            return true;
        }
    }

    /** G — Flame Dash: high-speed blazing dash ignoring damage and igniting mobs you fly past. */
    private class FlameDash implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("torch_dash"); }
        public int cooldownTicks() { return 55; }
        public int energyCost() { return 20; }
        public int instabilityGain() { return 16; }

        public boolean activate(ServerPlayer player, float power) {
            Vec3 look = player.getLookAngle().normalize();
            Vec3 vel = new Vec3(look.x * 2.1, Math.max(0.25, look.y * 1.4 + 0.25), look.z * 2.1);
            dashes.put(player.getUUID(), new DashState(14, vel, power));
            Vec3 origin = player.position().add(0, 0.7, 0);
            SpawnVfxS2C.broadcast(player.level(), VfxType.THRUSTER_FLARE, origin,
                    origin.subtract(look.scale(3.0)), 2.5F, 0xFFFF6818, 12, 0.18F, -1);
            spawnFireRing(player.level(), player.position().add(0, 0.2, 0), 3.6, 20);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 1.1F);
            return true;
        }
    }

    /** V — Solar Shield: 8s fire aura burning & pushing back attackers (15 recoil fire damage). */
    private class SolarShield implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("torch_shield"); }
        public int cooldownTicks() { return 160; }
        public int energyCost() { return 30; }
        public int instabilityGain() { return 18; }

        public boolean activate(ServerPlayer player, float power) {
            solarShieldTicks.put(player.getUUID(), 160);
            spawnFireRing(player.level(), player.position().add(0, 0.9, 0), 3.4, 24);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.75F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.solar_shield_active"), true);
            return true;
        }
    }

    /** C — Supernova: massive 14-block radial fire explosion dealing 85 damage + launch + ignite. */
    private static class Supernova implements Ability {
        private static final double RADIUS = 14.0;

        public Identifier id() { return DoomsdayHeroes.id("torch_supernova"); }
        public int cooldownTicks() { return 180; }
        public int energyCost() { return 45; }
        public int instabilityGain() { return 32; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 center = player.position();
            SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, center.add(0, 1.0, 0),
                    (float) RADIUS, 0xFFFF5E14, 24, 0.92F);
            SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_RING, center.add(0, 0.35, 0),
                    (float) (RADIUS * 1.15), 0xFFFFB22E, 22, 0.0F);
            level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 1.0, center.z, 10, 4.5, 1.6, 4.5, 0.0);
            level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 1.0, center.z, 55, 5.2, 2.0, 5.2, 0.24);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.6F);

            float damage = 85.0F * power; // 85 base, 127.5 at 60+ instability
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(RADIUS), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, damage);
                victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), 200));
                knockbackFrom(victim, center, 2.0, 1.1);
            }
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.supernova_active"), true);
            return true;
        }
    }
}
