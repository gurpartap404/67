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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ThorKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("thor");

    private final Map<UUID, LeapState> leaps = new HashMap<>();
    private final Map<UUID, Integer> fallGraceTicks = new HashMap<>();
    private final Map<UUID, StormState> storms = new HashMap<>();

    private final Ability primary = new BifrostLightning();
    private final Ability secondary = new ThunderLeap();
    private final Ability tertiary = new StormcallAura();
    private final Ability quaternary = new GodBlast();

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
        leaps.remove(uuid);
        fallGraceTicks.remove(uuid);
        storms.remove(uuid);
    }

    @Override
    public boolean allowDamage(ServerPlayer player, DamageSource source, float amount) {
        UUID uuid = player.getUUID();
        if (source.is(DamageTypeTags.IS_FALL) && (leaps.containsKey(uuid) || fallGraceTicks.containsKey(uuid))) {
            return false;
        }
        return true;
    }

    @Override
    public void tick(ServerPlayer player) {
        UUID uuid = player.getUUID();
        ServerLevel level = player.level();

        Integer grace = fallGraceTicks.get(uuid);
        if (grace != null) {
            if (grace <= 1) fallGraceTicks.remove(uuid);
            else fallGraceTicks.put(uuid, grace - 1);
        }

        LeapState leap = leaps.get(uuid);
        if (leap != null) {
            leap.ticks++;
            player.resetFallDistance();

            if (leap.phase == LeapPhase.LAUNCH) {
                // Phase 1: Dramatic skyward launch (~12-16 blocks) with swirling sparks
                spawnRing(level, player.position().add(0, 0.5, 0), 1.6, 12);
                if (leap.ticks >= 10) {
                    leap.phase = LeapPhase.HANGTIME;
                    leap.phaseTicks = 0;
                    player.setDeltaMovement(leap.forward.x * 0.12, 0.04, leap.forward.z * 0.12);
                    player.hurtMarked = true;
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.9F, 1.3F);
                }
            } else if (leap.phase == LeapPhase.HANGTIME) {
                // Phase 2: Brief mid-air cinematic hangtime (~0.35s)
                leap.phaseTicks++;
                player.setDeltaMovement(leap.forward.x * 0.1, 0.03, leap.forward.z * 0.1);
                player.hurtMarked = true;
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
                spawnRing(level, player.position().add(0, 1.0, 0), 2.2, 16);
                if (leap.phaseTicks >= 7) {
                    leap.phase = LeapPhase.DIVE;
                    leap.phaseTicks = 0;
                    player.setDeltaMovement(leap.forward.x * 0.35, -2.8, leap.forward.z * 0.35);
                    player.hurtMarked = true;
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
            } else {
                // Phase 3: Meteor Dive straight down to ground
                leap.phaseTicks++;
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        player.getX(), player.getY() + 0.8, player.getZ(),
                        12, 0.45, 0.7, 0.45, 0.22);
                if (!player.onGround()) {
                    player.setDeltaMovement(leap.forward.x * 0.35, -2.8, leap.forward.z * 0.35);
                    player.hurtMarked = true;
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
                if (player.onGround() || leap.phaseTicks >= 40) {
                    leaps.remove(uuid);
                    detonateSlam(player, level, leap.power);
                    fallGraceTicks.put(uuid, 18);
                }
            }
        }

        StormState storm = storms.get(uuid);
        if (storm != null) {
            storm.remainingTicks--;
            if (storm.remainingTicks % 4 == 0) {
                spawnRing(level, player.position().add(0, 0.35, 0), 4.6, 20);
                strikeAuraBolt(player, level, storm.power);
            }
            if (storm.remainingTicks <= 0) {
                storms.remove(uuid);
            }
        }
    }

    private static void detonateSlam(ServerPlayer player, ServerLevel level, float power) {
        Vec3 center = player.position();
        spawnVisualBolt(level, center, 0.42F, 12, 0.72F);
        // Massive circular ring of 10 procedural jagged lightning bolts radiating outward
        int ringBolts = 10;
        double boltRadius = 6.0;
        for (int i = 0; i < ringBolts; i++) {
            double angle = (Math.PI * 2.0 * i) / ringBolts;
            Vec3 bp = center.add(Math.cos(angle) * boltRadius, 0.0, Math.sin(angle) * boltRadius);
            spawnVisualBolt(level, bp, 0.28F, 11, 0.0F);
        }

        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5, center.z, 8, 2.8, 0.5, 2.8, 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.5, center.z, 48, 3.8, 0.9, 3.8, 0.34);
        spawnRing(level, center.add(0, 0.20, 0), 4.5, 14);
        spawnRing(level, center.add(0, 0.28, 0), 8.2, 18);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 0.72F);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.85F);

        double radius = 7.5;
        float damage = 65.0F * power; // 65 base, 97.5 at 60+ instability
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius), e -> e != player && e.isAlive())) {
            hurtMagic(level, victim, player, damage, true);
            knockbackFrom(victim, center, 1.8, 1.25);
        }
    }

    private static void strikeAuraBolt(ServerPlayer player, ServerLevel level, float power) {
        Vec3 origin = player.position();
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(origin, origin).inflate(10.0), e -> e != player && e.isAlive());

        Vec3 strikePos;
        if (!nearby.isEmpty() && level.random.nextFloat() < 0.8F) {
            LivingEntity target = nearby.get(level.random.nextInt(nearby.size()));
            strikePos = target.position();
        } else {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double dist = 2.8 + level.random.nextDouble() * 4.5;
            strikePos = new Vec3(origin.x + Math.cos(angle) * dist, origin.y, origin.z + Math.sin(angle) * dist);
        }

        spawnVisualBolt(level, strikePos, 0.26F, 9, 0.14F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                strikePos.x, strikePos.y + 0.5, strikePos.z,
                16, 0.85, 0.95, 0.85, 0.22);
        level.playSound(null, strikePos.x, strikePos.y, strikePos.z,
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.75F, 0.95F + level.random.nextFloat() * 0.25F);

        float damage = 35.0F * power; // 35 base, 52.5 at 60+ instability
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(strikePos, strikePos).inflate(3.2), e -> e != player && e.isAlive())) {
            int savedInvuln = victim.invulnerableTime;
            victim.invulnerableTime = 0;
            victim.hurtServer(level, level.damageSources().indirectMagic(player, player), damage);
            victim.invulnerableTime = Math.max(savedInvuln, victim.invulnerableTime);
            knockbackFrom(victim, strikePos, 0.85, 0.45);
        }
    }

    private static void spawnVisualBolt(ServerLevel level, Vec3 pos) {
        spawnVisualBolt(level, pos, 0.30F, 10, 0.20F);
    }

    private static void spawnVisualBolt(ServerLevel level, Vec3 groundPos, float width, int durationTicks, float shake) {
        Vec3 skyTop = groundPos.add(
                (level.random.nextDouble() - 0.5) * 4.5,
                26.0 + level.random.nextDouble() * 8.0,
                (level.random.nextDouble() - 0.5) * 4.5);
        SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, skyTop, groundPos,
                width, 0xFF55C8FF, durationTicks, shake, -1);
    }

    private static void spawnRing(ServerLevel level, Vec3 center, double radius, int durationOrPoints) {
        int ticks = Math.max(8, Math.min(20, durationOrPoints / 2 + 6));
        SpawnVfxS2C.broadcastPoint(level, VfxType.LIGHTNING_RING, center,
                (float) radius, 0xFF5CCEFF, ticks, 0.0F);
    }

    private static void hurtMagic(ServerLevel level, LivingEntity victim, ServerPlayer caster,
                                  float damage, boolean ignoreInvuln) {
        int savedInvuln = victim.invulnerableTime;
        if (ignoreInvuln) victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), damage);
        if (ignoreInvuln) victim.invulnerableTime = Math.max(savedInvuln, victim.invulnerableTime);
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

    private static Vec3 raycastTarget(ServerPlayer player, ServerLevel level, double range) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = eyePos.add(look.scale(range));

        BlockHitResult blockHit = level.clip(new ClipContext(
                eyePos, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player,
                eyePos.add(look.scale(0.6)),
                traceEnd,
                new AABB(eyePos, traceEnd).inflate(1.4),
                e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                eyePos.distanceToSqr(traceEnd));

        if (entityHit != null && entityHit.getEntity() != player) {
            return entityHit.getEntity().position();
        }
        if (blockHit.getType() != HitResult.Type.MISS) {
            return blockHit.getLocation();
        }
        Vec3 airPoint = eyePos.add(look.scale(32.0));
        BlockHitResult groundHit = level.clip(new ClipContext(
                airPoint, airPoint.subtract(0, 128.0, 0),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return groundHit.getType() != HitResult.Type.MISS ? groundHit.getLocation() : airPoint;
    }

    private enum LeapPhase {
        LAUNCH, HANGTIME, DIVE
    }

    private static final class LeapState {
        int ticks;
        int phaseTicks;
        LeapPhase phase = LeapPhase.LAUNCH;
        final Vec3 forward;
        final float power;

        LeapState(Vec3 forward, float power) {
            this.forward = forward;
            this.power = power;
        }
    }

    private static final class StormState {
        int remainingTicks;
        final float power;

        StormState(int remainingTicks, float power) {
            this.remainingTicks = remainingTicks;
            this.power = power;
        }
    }

    /** R — Bifrost Lightning: 50 base damage (75 at 60+ instability), big AoE knockback, Haste II + Strength II. */
    private static class BifrostLightning implements Ability {
        private static final double RANGE = 64.0, RADIUS = 5.5;

        public Identifier id() { return DoomsdayHeroes.id("thor_lightning"); }
        public int cooldownTicks() { return 40; }
        public int energyCost() { return 20; }
        public int instabilityGain() { return 24; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 target = raycastTarget(player, level, RANGE);

            spawnVisualBolt(level, target, 0.40F, 12, 0.36F);
            level.sendParticles(ParticleTypes.EXPLOSION, target.x, target.y + 0.6, target.z, 4, 0.9, 0.4, 0.9, 0.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    target.x, target.y + 0.8, target.z,
                    28, 1.8, 1.1, 1.8, 0.28);
            spawnRing(level, target.add(0, 0.22, 0), RADIUS, 16);
            level.playSound(null, target.x, target.y, target.z,
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 0.85F);
            level.playSound(null, target.x, target.y, target.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85F, 1.1F);

            float damage = 50.0F * power; // 50 base, 75 at 60+ instability
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(target, target).inflate(RADIUS), e -> e != player && e.isAlive())) {
                int savedInvuln = victim.invulnerableTime;
                victim.invulnerableTime = 0;
                victim.hurtServer(level, level.damageSources().indirectMagic(player, player), damage);
                victim.invulnerableTime = Math.max(savedInvuln, victim.invulnerableTime);
                knockbackFrom(victim, target, 1.55, 0.72);
            }

            player.addEffect(new MobEffectInstance(MobEffects.HASTE, 160, 1));
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 1));
            return true;
        }
    }

    /** G — Bring Me Thanos Sky-Smash: launch high up, brief hangtime, meteor dive, 10-bolt lightning ring (65+ AoE). */
    private class ThunderLeap implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("thor_leap"); }
        public int cooldownTicks() { return 70; }
        public int energyCost() { return 25; }
        public int instabilityGain() { return 22; }

        public boolean activate(ServerPlayer player, float power) {
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            Vec3 forward = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : Vec3.ZERO;

            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }

            // Shoot high straight up (~12-16 blocks) with a slight forward arc
            player.setDeltaMovement(forward.x * 0.45, 1.65, forward.z * 0.45);
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.resetFallDistance();

            ServerLevel level = player.level();
            SpawnVfxS2C.broadcastPoint(level, VfxType.LIGHTNING_RING, player.position().add(0, 0.2, 0),
                    3.6F, 0xFF66D8FF, 12, 0.22F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    player.getX(), player.getY() + 0.5, player.getZ(),
                    24, 0.8, 0.8, 0.8, 0.24);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.95F, 1.4F);

            leaps.put(player.getUUID(), new LeapState(forward, power));
            fallGraceTicks.put(player.getUUID(), 120);
            return true;
        }
    }

    /** V — Stormcall Aura: strikes every 4t for 35 damage per bolt over 8s (160t). */
    private class StormcallAura implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("thor_stormcall"); }
        public int cooldownTicks() { return 180; }
        public int energyCost() { return 35; }
        public int instabilityGain() { return 25; }

        public boolean activate(ServerPlayer player, float power) {
            storms.put(player.getUUID(), new StormState(160, power));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 1));

            ServerLevel level = player.level();
            spawnRing(level, player.position().add(0, 0.4, 0), 4.8, 18);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 0.8F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.stormcall_active"), true);
            return true;
        }
    }

    /** C — God-Blast: massive forward lightning beam/shockwave dealing 80 damage (120 at high instability) in a line. */
    private static class GodBlast implements Ability {
        private static final double LENGTH = 48.0;
        private static final double HALF_WIDTH = 3.5;

        public Identifier id() { return DoomsdayHeroes.id("thor_godblast"); }
        public int cooldownTicks() { return 160; }
        public int energyCost() { return 45; }
        public int instabilityGain() { return 30; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 eye = player.getEyePosition();
            Vec3 dir = player.getLookAngle().normalize();
            Vec3 start = eye.add(dir.scale(1.4));
            Vec3 end = start.add(dir.scale(LENGTH));

            // Massive forward jagged lightning beam + parallel crackling arcs + descending bolts
            SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, start, end,
                    0.55F, 0xFF4CC4FF, 15, 0.65F, -1);
            SpawnVfxS2C.broadcast(level, VfxType.PLASMA_BEAM, start, end,
                    0.42F, 0xFF70DAFF, 12, 0.0F, -1);
            for (int i = 10; i <= 42; i += 10) {
                Vec3 p = start.add(dir.scale(i));
                spawnVisualBolt(level, p, 0.28F, 11, 0.0F);
                level.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 2, 0.5, 0.5, 0.5, 0.0);
            }
            SpawnVfxS2C.broadcastPoint(level, VfxType.LIGHTNING_RING, player.position().add(0, 0.2, 0),
                    5.5F, 0xFF66D8FF, 14, 0.0F);

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 0.65F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.85F);

            float damage = 80.0F * power; // 80 base, 120 at 60+ instability
            AABB corridor = new AABB(start, end).inflate(HALF_WIDTH);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    corridor, e -> e != player && e.isAlive())) {
                Vec3 toVictim = victim.getBoundingBox().getCenter().subtract(start);
                double proj = toVictim.dot(dir);
                if (proj < 0 || proj > LENGTH) continue;
                Vec3 closest = start.add(dir.scale(proj));
                if (victim.getBoundingBox().getCenter().distanceToSqr(closest) > HALF_WIDTH * HALF_WIDTH) continue;

                hurtMagic(level, victim, player, damage, true);
                victim.setDeltaMovement(dir.x * 1.9, Math.max(victim.getDeltaMovement().y, 0.85), dir.z * 1.9);
                victim.hurtMarked = true;
                if (victim instanceof ServerPlayer sp) {
                    sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                }
            }

            player.displayClientMessage(Component.translatable("message.doomsdayheroes.godblast_active"), true);
            return true;
        }
    }
}
