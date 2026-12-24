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
import java.util.Map;
import java.util.UUID;

public class MrFantasticKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("mr_fantastic");

    private static final Identifier BLOCK_REACH_ID = DoomsdayHeroes.id("elastic_block_reach");
    private static final Identifier ENTITY_REACH_ID = DoomsdayHeroes.id("elastic_entity_reach");

    private final Map<UUID, TangleState> tangles = new HashMap<>();

    private final Ability primary = new ElasticGrapple();
    private final Ability secondary = new StretchSweep();
    private final Ability tertiary = new TangleLock();
    private final Ability quaternary = new GiantFistSlam();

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
    public void onEquip(ServerPlayer player) {
        AttributeInstance blockReach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        if (blockReach != null && !blockReach.hasModifier(BLOCK_REACH_ID)) {
            blockReach.addTransientModifier(new AttributeModifier(BLOCK_REACH_ID, 3.0, AttributeModifier.Operation.ADD_VALUE));
        }
        AttributeInstance entityReach = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (entityReach != null && !entityReach.hasModifier(ENTITY_REACH_ID)) {
            entityReach.addTransientModifier(new AttributeModifier(ENTITY_REACH_ID, 3.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onRemove(ServerPlayer player) {
        AttributeInstance blockReach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        if (blockReach != null) blockReach.removeModifier(BLOCK_REACH_ID);
        AttributeInstance entityReach = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (entityReach != null) entityReach.removeModifier(ENTITY_REACH_ID);
        tangles.remove(player.getUUID());
    }

    @Override
    public boolean allowDamage(ServerPlayer player, DamageSource source, float amount) {
        // Full fall-damage immunity
        return !source.is(DamageTypeTags.IS_FALL);
    }

    @Override
    public void tick(ServerPlayer player) {
        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, true, false, true));
        }

        UUID uuid = player.getUUID();
        TangleState tangle = tangles.get(uuid);
        if (tangle != null) {
            tangle.remainingTicks--;
            ServerLevel level = player.level();
            if (tangle.remainingTicks % 20 == 0) {
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(tangle.center, tangle.center).inflate(8.5),
                        e -> e != player && e.isAlive() && e.hasEffect(MobEffects.SLOWNESS))) {
                    hurtMagicIgnoreInvuln(level, victim, player, 8.0F * tangle.power);
                    level.sendParticles(ParticleTypes.END_ROD,
                            victim.getX(), victim.getY() + 1.0, victim.getZ(), 5, 0.3, 0.4, 0.3, 0.04);
                }
            }
            if (tangle.remainingTicks <= 0) tangles.remove(uuid);
        }
    }

    private static void spawnElasticLine(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 diff = to.subtract(from);
        int steps = Math.max(8, (int) (diff.length() * 2.0));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            level.sendParticles(ParticleTypes.END_ROD,
                    from.x + diff.x * t, from.y + diff.y * t, from.z + diff.z * t,
                    1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    private static void hurtMagicIgnoreInvuln(ServerLevel level, LivingEntity victim, ServerPlayer caster, float damage) {
        int saved = victim.invulnerableTime;
        victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), damage);
        victim.invulnerableTime = Math.max(saved, victim.invulnerableTime);
    }

    private static void push(LivingEntity target, Vec3 vel) {
        target.setDeltaMovement(vel);
        target.hurtMarked = true;
        if (target instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        }
    }

    private static final class TangleState {
        int remainingTicks;
        final Vec3 center;
        final float power;

        TangleState(int remainingTicks, Vec3 center, float power) {
            this.remainingTicks = remainingTicks;
            this.center = center;
            this.power = power;
        }
    }

    /** R — Elastic Grapple: 48-block grapple pull toward targeted block or yanks mobs toward you. */
    private static class ElasticGrapple implements Ability {
        private static final double RANGE = 48.0;

        public Identifier id() { return DoomsdayHeroes.id("elastic_grapple"); }
        public int cooldownTicks() { return 25; }
        public int energyCost() { return 12; }
        public int instabilityGain() { return 10; }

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
                    new AABB(eye, traceEnd).inflate(1.4),
                    e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    eye.distanceToSqr(traceEnd));

            if (entityHit != null && entityHit.getEntity() instanceof LivingEntity victim && victim != player) {
                Vec3 targetPos = victim.getBoundingBox().getCenter();
                spawnElasticLine(level, eye.add(look.scale(0.6)), targetPos);
                Vec3 yank = eye.subtract(targetPos);
                double dist = yank.length();
                if (dist > 1.0) {
                    push(victim, yank.normalize().scale(Math.min(2.6, 0.9 + dist * 0.08)).add(0, 0.35, 0));
                }
                hurtMagicIgnoreInvuln(level, victim, player, 18.0F * power);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9F, 1.35F);
                return true;
            }

            if (blockHit.getType() != HitResult.Type.MISS) {
                Vec3 anchor = blockHit.getLocation();
                spawnElasticLine(level, eye.add(look.scale(0.6)), anchor);
                Vec3 pull = anchor.subtract(player.position());
                double dist = pull.length();
                if (dist > 0.5) {
                    push(player, pull.normalize().scale(Math.min(2.8, 1.1 + dist * 0.06)).add(0, 0.42, 0));
                    player.resetFallDistance();
                }
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9F, 1.1F);
                return true;
            }
            return false;
        }
    }

    /** G — Stretch Sweep: wide 12-block frontal shockwave arc knocking back & dealing 30 damage. */
    private static class StretchSweep implements Ability {
        private static final double RANGE = 12.0;

        public Identifier id() { return DoomsdayHeroes.id("elastic_sweep"); }
        public int cooldownTicks() { return 45; }
        public int energyCost() { return 20; }
        public int instabilityGain() { return 16; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 origin = player.position().add(0, 1.0, 0);
            Vec3 flatLook = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
            Vec3 forward = flatLook.lengthSqr() > 1.0E-4 ? flatLook.normalize() : new Vec3(0, 0, 1);

            for (int deg = -60; deg <= 60; deg += 10) {
                double rad = Math.toRadians(deg);
                double cos = Math.cos(rad), sin = Math.sin(rad);
                Vec3 dir = new Vec3(forward.x * cos - forward.z * sin, 0, forward.x * sin + forward.z * cos);
                for (double r = 2.0; r <= RANGE; r += 2.0) {
                    Vec3 p = origin.add(dir.scale(r));
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
                    level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 1, 0.15, 0.1, 0.15, 0.02);
                }
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.75F);

            float damage = 30.0F * power;
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(origin, origin).inflate(RANGE), e -> e != player && e.isAlive())) {
                Vec3 toV = victim.position().subtract(player.position());
                Vec3 flatV = new Vec3(toV.x, 0, toV.z);
                double dist = flatV.length();
                if (dist > RANGE || (dist > 0.1 && flatV.normalize().dot(forward) < 0.35)) continue;
                hurtMagicIgnoreInvuln(level, victim, player, damage);
                Vec3 kbDir = dist > 0.1 ? flatV.normalize() : forward;
                push(victim, new Vec3(kbDir.x * 1.75, 0.65, kbDir.z * 1.75));
            }
            return true;
        }
    }

    /** V — Tangle Lock: traps nearby mobs in place (Slowness X + Mining Fatigue + Glowing) for 6s with periodic squeeze dmg. */
    private class TangleLock implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("elastic_tangle"); }
        public int cooldownTicks() { return 140; }
        public int energyCost() { return 30; }
        public int instabilityGain() { return 20; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 center = player.position();
            tangles.put(player.getUUID(), new TangleState(120, center, power));

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(8.5), e -> e != player && e.isAlive())) {
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 9));       // Slowness X
                victim.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 120, 2)); // Mining Fatigue III
                victim.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
                hurtMagicIgnoreInvuln(level, victim, player, 12.0F * power);
                level.sendParticles(ParticleTypes.END_ROD,
                        victim.getX(), victim.getY() + 1.0, victim.getZ(), 12, 0.4, 0.5, 0.4, 0.06);
            }
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.85F, 1.35F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.tangle_active"), true);
            return true;
        }
    }

    /** C — Giant Fist Slam: massive forward punch shockwave dealing 55 AoE damage + heavy knockback. */
    private static class GiantFistSlam implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("elastic_fist_slam"); }
        public int cooldownTicks() { return 120; }
        public int energyCost() { return 35; }
        public int instabilityGain() { return 24; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 center = player.getEyePosition().add(look.scale(7.5));
            spawnElasticLine(level, player.getEyePosition().add(look.scale(1.0)), center);

            level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 8, 2.2, 1.2, 2.2, 0.0);
            level.sendParticles(ParticleTypes.CLOUD, center.x, center.y, center.z, 34, 2.8, 1.0, 2.8, 0.14);
            level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 26, 2.5, 1.2, 2.5, 0.2);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.75F);

            float damage = 55.0F * power;
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(5.8), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, damage);
                Vec3 diff = victim.position().subtract(player.position());
                Vec3 flat = new Vec3(diff.x, 0, diff.z);
                Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(look.x, 0, look.z).normalize();
                push(victim, new Vec3(dir.x * 1.95, 0.85, dir.z * 1.95));
            }
            return true;
        }
    }
}
