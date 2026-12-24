package com.example.doomsday.kit;

import com.example.doomsday.DoomsdayHeroes;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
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

    @Override
    public Identifier id() { return ID; }

    @Override
    public Ability ability(AbilitySlot slot) {
        return switch (slot) {
            case PRIMARY -> primary;
            case SECONDARY -> secondary;
            case TERTIARY -> tertiary;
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
            if (!player.onGround()) leap.leftGround = true;

            if (leap.ticks % 2 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        player.getX(), player.getY() + 0.8, player.getZ(),
                        6, 0.35, 0.45, 0.35, 0.1);
            }

            boolean landed = (leap.leftGround && player.onGround()) || (leap.ticks >= 4 && player.onGround());
            if (landed || leap.ticks >= 50) {
                leaps.remove(uuid);
                if (landed) {
                    detonateSlam(player, level, leap.power);
                    fallGraceTicks.put(uuid, 12);
                }
            }
        }

        StormState storm = storms.get(uuid);
        if (storm != null) {
            storm.remainingTicks--;
            if (storm.remainingTicks % 4 == 0) {
                spawnRing(level, player.position().add(0, 0.35, 0), 4.2, 18);
            }
            if (storm.remainingTicks % 6 == 0) {
                strikeAuraBolt(player, level, storm.power);
            }
            if (storm.remainingTicks <= 0) {
                storms.remove(uuid);
            }
        }
    }

    private static void detonateSlam(ServerPlayer player, ServerLevel level, float power) {
        Vec3 center = player.position();
        spawnVisualBolt(level, center);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.4, center.z, 4, 0.8, 0.25, 0.8, 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.4, center.z, 48, 2.3, 0.45, 2.3, 0.28);
        spawnRing(level, center.add(0, 0.25, 0), 5.0, 26);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 0.95F);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85F, 1.1F);

        double radius = 5.0;
        float damage = 28.0F * power; // 28 base, 42 at 60+ instability
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius), e -> e != player && e.isAlive())) {
            hurtMagic(level, victim, player, damage, true);
            knockbackFrom(victim, center, 1.35, 0.85);
        }
    }

    private static void strikeAuraBolt(ServerPlayer player, ServerLevel level, float power) {
        Vec3 origin = player.position();
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(origin, origin).inflate(9.0), e -> e != player && e.isAlive());

        Vec3 strikePos;
        if (!nearby.isEmpty() && level.random.nextFloat() < 0.75F) {
            LivingEntity target = nearby.get(level.random.nextInt(nearby.size()));
            strikePos = target.position();
        } else {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double dist = 2.6 + level.random.nextDouble() * 3.8;
            strikePos = new Vec3(origin.x + Math.cos(angle) * dist, origin.y, origin.z + Math.sin(angle) * dist);
        }

        LightningBolt bolt = spawnVisualBolt(level, strikePos);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                strikePos.x, strikePos.y + 0.5, strikePos.z,
                20, 0.75, 0.9, 0.75, 0.2);
        level.playSound(null, strikePos.x, strikePos.y, strikePos.z,
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.75F, 0.95F + level.random.nextFloat() * 0.25F);

        float damage = 24.0F * power; // 24 base, 36 at 60+ instability
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(strikePos, strikePos).inflate(3.0), e -> e != player && e.isAlive())) {
            int savedInvuln = victim.invulnerableTime;
            victim.invulnerableTime = 0;
            victim.hurtServer(level, level.damageSources().indirectMagic(bolt != null ? bolt : player, player), damage);
            victim.invulnerableTime = Math.max(savedInvuln, victim.invulnerableTime);
            knockbackFrom(victim, strikePos, 0.75, 0.38);
        }
    }

    private static LightningBolt spawnVisualBolt(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) return null;
        bolt.snapTo(pos);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
        return bolt;
    }

    private static void spawnRing(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0 * i) / points;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    center.x + Math.cos(angle) * radius,
                    center.y,
                    center.z + Math.sin(angle) * radius,
                    1, 0.05, 0.05, 0.05, 0.02);
        }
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

    private static final class LeapState {
        int ticks;
        boolean leftGround;
        final float power;

        LeapState(float power) {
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

    /** R — Bifrost Lightning: 35 base damage (52.5 at 60+ instability), wider shockwave, Haste II + Strength II. */
    private static class BifrostLightning implements Ability {
        private static final double RANGE = 56.0, RADIUS = 5.0;

        public Identifier id() { return DoomsdayHeroes.id("thor_lightning"); }
        public int cooldownTicks() { return 50; }
        public int energyCost() { return 25; }
        public int instabilityGain() { return 28; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 start = player.getEyePosition();
            HitResult block = player.pick(RANGE, 1.0F, false);
            Vec3 end = block.getType() == HitResult.Type.MISS
                    ? start.add(player.getLookAngle().scale(RANGE)) : block.getLocation();

            EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, start, end,
                    new AABB(start, end).inflate(1.4),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    start.distanceToSqr(end));
            if (entity == null && block.getType() == HitResult.Type.MISS) return false;
            Vec3 target = entity != null ? entity.getEntity().position() : block.getLocation();

            LightningBolt bolt = spawnVisualBolt(level, target);
            if (bolt == null) return false;

            level.sendParticles(ParticleTypes.EXPLOSION, target.x, target.y + 0.6, target.z, 3, 0.7, 0.4, 0.7, 0.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    target.x, target.y + 0.8, target.z,
                    44, 1.8, 1.2, 1.8, 0.28);
            spawnRing(level, target.add(0, 0.3, 0), RADIUS, 26);
            level.playSound(null, target.x, target.y, target.z,
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 0.9F);
            level.playSound(null, target.x, target.y, target.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7F, 1.15F);

            float damage = 35.0F * power; // 35 base, 52.5 at 60+ instability
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(target, target).inflate(RADIUS), e -> e != player && e.isAlive())) {
                int savedInvuln = victim.invulnerableTime;
                victim.invulnerableTime = 0;
                victim.hurtServer(level, level.damageSources().indirectMagic(bolt, player), damage);
                victim.invulnerableTime = Math.max(savedInvuln, victim.invulnerableTime);
                knockbackFrom(victim, target, 1.25, 0.58);
            }

            player.addEffect(new MobEffectInstance(MobEffects.HASTE, 140, 1));
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 140, 1));
            return true;
        }
    }

    /** G — Thunder Leap / Slam: launch forward and detonate on landing for 28 AoE damage + high knockback. */
    private class ThunderLeap implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("thor_leap"); }
        public int cooldownTicks() { return 65; }
        public int energyCost() { return 25; }
        public int instabilityGain() { return 18; }

        public boolean activate(ServerPlayer player, float power) {
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            Vec3 forward = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : Vec3.ZERO;

            double vy = Math.max(0.62, look.y * 0.75 + 0.52);
            player.setDeltaMovement(forward.x * 1.55, vy, forward.z * 1.55);
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.resetFallDistance();

            ServerLevel level = player.level();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    player.getX(), player.getY() + 0.5, player.getZ(),
                    22, 0.55, 0.55, 0.55, 0.22);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.75F, 1.4F);

            leaps.put(player.getUUID(), new LeapState(power));
            fallGraceTicks.put(player.getUUID(), 60);
            return true;
        }
    }

    /** V — Stormcall Aura: ring of rapid lightning strikes every 6t for 7s (24 dmg each) + Speed II & Resistance. */
    private class StormcallAura implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("thor_stormcall"); }
        public int cooldownTicks() { return 200; }
        public int energyCost() { return 40; }
        public int instabilityGain() { return 25; }

        public boolean activate(ServerPlayer player, float power) {
            storms.put(player.getUUID(), new StormState(140, power));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 140, 1));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 140, 0));

            ServerLevel level = player.level();
            spawnRing(level, player.position().add(0, 0.4, 0), 4.2, 24);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.95F, 0.8F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.stormcall_active"), true);
            return true;
        }
    }
}
