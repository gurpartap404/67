package com.example.doomsday.kit;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import com.example.doomsday.power.Ability;
import com.example.doomsday.power.AbilitySlot;
import com.example.doomsday.power.BeamManager;
import com.example.doomsday.power.HeroKit;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Scarlet Witch boss kit (chaos_prism):
 *   Passives: Creative-style flight (via PowerManager), +14 Armor, Resistance II, Fire/Lava immunity,
 *             floating crimson chaos embers around hands.
 *   R — Chaos Beam: Zero-cooldown hold-to-fire crimson chaos beam (BeamStateS2C persistent renderer).
 *   G — Telekinetic Lift & Slam: Grabs enemies in a 10-block sphere around crosshair, levitates them
 *       ~8 blocks up with spinning crimson rings for 1.5s, then slams them into the ground for 55 AoE dmg.
 *   V — Hex Shield / Reality Warp: 8s crimson hexagonal energy dome (Absorption VIII + Resistance III)
 *       reflecting incoming damage/projectiles and pushing enemies away.
 *   C — Reality Collapse: 16-block crimson chaos sphere expansion — 110 magic dmg, sky-launch,
 *       8 jagged crimson lightning bolts around the ring, heavy screen shake.
 */
public class ScarletWitchKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("scarlet_witch");
    private static final Identifier ARMOR_ID = DoomsdayHeroes.id("scarlet_armor");

    private final Ability primary = new ChaosBeam();
    private final Ability secondary = new TelekineticLiftSlam();
    private final Ability tertiary = new HexShield();
    private final Ability quaternary = new RealityCollapse();

    private final Map<UUID, Integer> shieldTicks = new HashMap<>();
    private final Map<UUID, List<TelekinesisHold>> telekinesis = new HashMap<>();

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
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null && !armor.hasModifier(ARMOR_ID)) {
            armor.addTransientModifier(new AttributeModifier(ARMOR_ID, 14.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onRemove(ServerPlayer player) {
        UUID uuid = player.getUUID();
        shieldTicks.remove(uuid);
        telekinesis.remove(uuid);
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(ARMOR_ID);
    }

    @Override
    public boolean allowDamage(ServerPlayer player, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FIRE)) return false;

        int shield = shieldTicks.getOrDefault(player.getUUID(), 0);
        if (shield > 0 && source.getEntity() instanceof LivingEntity attacker && attacker != player) {
            ServerLevel level = player.level();
            float reflected = Math.max(10.0F, amount * 0.75F);
            hurtMagicIgnoreInvuln(level, attacker, player, reflected);
            Vec3 away = attacker.position().subtract(player.position());
            Vec3 flat = new Vec3(away.x, 0, away.z);
            Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
            attacker.setDeltaMovement(dir.x * 1.15, 0.42, dir.z * 1.15);
            attacker.hurtMarked = true;
            SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING,
                    attacker.position().add(0, 0.8, 0), 2.4F, 0xFFFF1845, 8, 0.0F);
            return amount <= 12.0F ? false : true;
        }
        return true;
    }

    @Override
    public void tick(ServerPlayer player) {
        UUID uuid = player.getUUID();
        ServerLevel level = player.level();

        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 1, true, false, true)); // Resistance II
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, true));
        }

        // Subtle floating crimson chaos embers around hands
        if (player.tickCount % 4 == 0) {
            double yawRad = Math.toRadians(player.getYRot());
            double rx = -Math.cos(yawRad) * 0.42;
            double rz = -Math.sin(yawRad) * 0.42;
            double hy = player.getY() + 1.05;
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX() + rx, hy, player.getZ() + rz, 2, 0.08, 0.08, 0.08, 0.01);
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX() - rx, hy, player.getZ() - rz, 2, 0.08, 0.08, 0.08, 0.01);
        }

        // Hex Shield continuous pushback + projectile reflection
        Integer shield = shieldTicks.get(uuid);
        if (shield != null) {
            if (shield % 4 == 0) {
                for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(4.5), e -> e != player && e.isAlive())) {
                    Vec3 diff = foe.position().subtract(player.position());
                    Vec3 flat = new Vec3(diff.x, 0, diff.z);
                    Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
                    foe.setDeltaMovement(dir.x * 0.85, Math.max(foe.getDeltaMovement().y, 0.25), dir.z * 0.85);
                    foe.hurtMarked = true;
                }
                for (Projectile proj : level.getEntitiesOfClass(Projectile.class,
                        player.getBoundingBox().inflate(4.8), p -> p.getOwner() != player)) {
                    Vec3 rev = proj.getDeltaMovement().scale(-1.25);
                    proj.setDeltaMovement(rev.lengthSqr() > 0.01 ? rev : new Vec3(0, 0.6, 0));
                    proj.hurtMarked = true;
                }
            }
            if (shield <= 1) shieldTicks.remove(uuid);
            else shieldTicks.put(uuid, shield - 1);
        }

        // Telekinetic Lift & Slam sequence
        List<TelekinesisHold> holds = telekinesis.get(uuid);
        if (holds != null) {
            Iterator<TelekinesisHold> it = holds.iterator();
            while (it.hasNext()) {
                TelekinesisHold h = it.next();
                h.ticksLeft--;
                if (h.ticksLeft > 0) {
                    if (h.ticksLeft % 4 == 0) {
                        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING,
                                h.center.add(0, 5.2 + Math.sin(h.ticksLeft * 0.35) * 1.4, 0),
                                7.2F, 0xFFFF1845, 6, 0.0F);
                    }
                    for (UUID targetId : h.targets) {
                        var ent = level.getEntity(targetId);
                        if (ent instanceof LivingEntity victim && victim.isAlive()) {
                            double targetY = h.center.y + 7.5;
                            double dy = (targetY - victim.getY()) * 0.22;
                            victim.setDeltaMovement(0, Math.max(-0.2, Math.min(0.65, dy)), 0);
                            victim.hurtMarked = true;
                            victim.resetFallDistance();
                            if (victim instanceof ServerPlayer sp) {
                                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                            }
                            if (h.ticksLeft % 3 == 0) {
                                level.sendParticles(ParticleTypes.CRIMSON_SPORE,
                                        victim.getX(), victim.getY() + 0.5, victim.getZ(), 3, 0.25, 0.25, 0.25, 0.02);
                            }
                        }
                    }
                } else {
                    // VIOLENT SLAM!
                    Vec3 slamCenter = h.center;
                    SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, slamCenter.add(0, 0.5, 0),
                            9.5F, 0xFFFF1845, 16, 0.9F);
                    SpawnVfxS2C.broadcastPoint(level, VfxType.SEISMIC_CRACK_RING, slamCenter.add(0, 0.15, 0),
                            10.5F, 0xFFFF2A55, 16, 0.0F);
                    level.playSound(null, slamCenter.x, slamCenter.y, slamCenter.z,
                            SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.3F, 0.72F);
                    for (UUID targetId : h.targets) {
                        var ent = level.getEntity(targetId);
                        if (ent instanceof LivingEntity victim && victim.isAlive()) {
                            victim.setDeltaMovement(0, -2.2, 0);
                            victim.hurtMarked = true;
                            if (victim instanceof ServerPlayer sp) {
                                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                            }
                            hurtMagicIgnoreInvuln(level, victim, player, 55.0F * h.power);
                        }
                    }
                    // Also hit anything standing in the slam impact zone
                    for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(slamCenter, slamCenter).inflate(7.5), e -> e != player && e.isAlive())) {
                        if (!h.targets.contains(nearby.getUUID())) {
                            hurtMagicIgnoreInvuln(level, nearby, player, 32.0F * h.power);
                            nearby.setDeltaMovement(0, 0.55, 0);
                            nearby.hurtMarked = true;
                        }
                    }
                    it.remove();
                }
            }
            if (holds.isEmpty()) telekinesis.remove(uuid);
        }
    }

    private static void hurtMagicIgnoreInvuln(ServerLevel level, LivingEntity victim, ServerPlayer caster, float damage) {
        int saved = victim.invulnerableTime;
        victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), damage);
        victim.invulnerableTime = Math.max(saved, victim.invulnerableTime);
    }

    private static final class TelekinesisHold {
        final Vec3 center;
        final List<UUID> targets;
        final float power;
        int ticksLeft = 30; // 1.5 seconds

        TelekinesisHold(Vec3 center, List<UUID> targets, float power) {
            this.center = center;
            this.targets = targets;
            this.power = power;
        }
    }

    private final class ChaosBeam implements Ability {
        private static final Identifier A_ID = DoomsdayHeroes.id("scarlet_chaos_beam");
        @Override public Identifier id() { return A_ID; }
        @Override public int energyCost() { return 0; }
        @Override public int cooldownTicks() { return 0; }
        @Override public int instabilityGain() { return 0; }

        @Override
        public boolean activate(ServerPlayer player, float power) {
            // Driven continuously by BeamStateC2S / BeamManager; this fallback starts a short pulse if tapped directly
            BeamManager.startHeld(player, AbilitySlot.PRIMARY, 0xFFFF1845, 58.0F, 32.0F, 20.0F, 4.0);
            return true;
        }
    }

    private final class TelekineticLiftSlam implements Ability {
        private static final Identifier A_ID = DoomsdayHeroes.id("scarlet_telekinetic_slam");
        @Override public Identifier id() { return A_ID; }
        @Override public int energyCost() { return 20; }
        @Override public int cooldownTicks() { return 90; }
        @Override public int instabilityGain() { return 10; }

        @Override
        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 maxEnd = eye.add(look.scale(36.0));
            BlockHitResult blockHit = level.clip(new ClipContext(
                    eye, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    player, eye.add(look.scale(0.6)), traceEnd,
                    new AABB(eye, traceEnd).inflate(1.5),
                    e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    eye.distanceToSqr(traceEnd));
            Vec3 center = entityHit != null ? entityHit.getEntity().position() : traceEnd;

            List<LivingEntity> grabbed = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(10.0), e -> e != player && e.isAlive());
            List<UUID> ids = new ArrayList<>();
            for (LivingEntity victim : grabbed) {
                ids.add(victim.getUUID());
                victim.addEffect(new MobEffectInstance(MobEffects.GLOWING, 35, 0, true, false, false));
                victim.setDeltaMovement(0, 0.9, 0);
                victim.hurtMarked = true;
            }
            telekinesis.computeIfAbsent(player.getUUID(), k -> new ArrayList<>())
                    .add(new TelekinesisHold(center, ids, power));

            SpawnVfxS2C.broadcastPoint(level, VfxType.SONIC_WAVE, center.add(0, 1.0, 0),
                    10.0F, 0xFFFF1845, 22, 0.25F);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.PLAYERS, 1.15F, 0.85F);
            return true;
        }
    }

    private final class HexShield implements Ability {
        private static final Identifier A_ID = DoomsdayHeroes.id("scarlet_hex_shield");
        @Override public Identifier id() { return A_ID; }
        @Override public int energyCost() { return 24; }
        @Override public int cooldownTicks() { return 160; }
        @Override public int instabilityGain() { return 10; }

        @Override
        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            shieldTicks.put(player.getUUID(), 160); // 8 seconds
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 7, false, true, true)); // Absorption VIII
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 2, false, true, true)); // Resistance III

            SpawnVfxS2C.broadcastEntity(level, VfxType.HEX_DOME, player,
                    4.2F, 0xFFFF1E4A, 160, 0.0F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.1F, 1.2F);
            return true;
        }
    }

    private final class RealityCollapse implements Ability {
        private static final Identifier A_ID = DoomsdayHeroes.id("scarlet_reality_collapse");
        @Override public Identifier id() { return A_ID; }
        @Override public int energyCost() { return 38; }
        @Override public int cooldownTicks() { return 240; }
        @Override public int instabilityGain() { return 22; }

        @Override
        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 center = player.position();
            double radius = 16.0;

            SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, center.add(0, 1.0, 0),
                    (float) radius, 0xFFFF1845, 24, 1.4F);
            SpawnVfxS2C.broadcastPoint(level, VfxType.LIGHTNING_RING, center.add(0, 0.2, 0),
                    (float) radius, 0xFFFF2450, 20, 0.0F);
            // 8 jagged crimson lightning bolts ringing the collapse zone
            for (int i = 0; i < 8; i++) {
                double ang = (Math.PI * 2.0 * i) / 8.0;
                double bx = center.x + Math.cos(ang) * 10.5;
                double bz = center.z + Math.sin(ang) * 10.5;
                Vec3 ground = new Vec3(bx, center.y, bz);
                SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT,
                        ground.add(0, 32, 0), ground, 0.42F, 0xFFFF1845, 16, 0.0F, -1);
            }

            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 1.0F, 0.78F);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.6F, 0.65F);

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(radius), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, 110.0F * power);
                Vec3 diff = victim.position().subtract(center);
                Vec3 flat = new Vec3(diff.x, 0, diff.z);
                Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
                victim.setDeltaMovement(dir.x * 2.1, 1.35, dir.z * 2.1);
                victim.hurtMarked = true;
                if (victim instanceof ServerPlayer sp) {
                    sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                }
            }
            return true;
        }
    }
}
