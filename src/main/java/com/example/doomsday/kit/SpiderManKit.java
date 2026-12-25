package com.example.doomsday.kit;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.SyncSkinVariantS2C;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Spider-Man — "Brand New Day" kit (web_shooter_core):
 *   Skin: spider_man.png, dynamically swaps to spider_man_black_eyes.png during C (Black-Eye Surge).
 *   Passives: Speed II, Jump Boost III, full fall-damage immunity, smooth wall-climbing.
 *   R — Web-Zip / Swing: 56-block elastic white web tether launching the player with momentum.
 *   G — Web-Snare Barrage: 3 rapid web globs trapping enemies (Slowness X + white ring VFX + slight pull).
 *   V — Spider-Sense Dodge: 3s hyper-reflex state auto-blinking out of incoming melee hits + Glowing threats.
 *   C — Black-Eye Surge: 12s toggle swapping skin to spider_man_black_eyes.png, Strength III, Speed III,
 *       dark shadow/crimson-black impact arcs on melee hits, and stronger R/G launches.
 */
public class SpiderManKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("spider_man");
    public static final String BLACK_EYES_VARIANT = "spider_man_black_eyes";

    private final Ability primary = new WebZip();
    private final Ability secondary = new WebSnareBarrage();
    private final Ability tertiary = new SpiderSenseDodge();
    private final Ability quaternary = new BlackEyeSurge();

    private final Map<UUID, Integer> surgeTicks = new HashMap<>();
    private final Map<UUID, Integer> dodgeTicks = new HashMap<>();
    private final Map<UUID, Integer> dodgeCooldown = new HashMap<>();
    private final Map<UUID, List<SnareBurst>> pendingSnares = new HashMap<>();
    private final Set<UUID> activeBlackEyes = new HashSet<>();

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

    public boolean isSurgeActive(UUID playerId) {
        return surgeTicks.getOrDefault(playerId, 0) > 0;
    }

    @Override
    public void onRemove(ServerPlayer player) {
        UUID uuid = player.getUUID();
        surgeTicks.remove(uuid);
        dodgeTicks.remove(uuid);
        dodgeCooldown.remove(uuid);
        pendingSnares.remove(uuid);
        if (activeBlackEyes.remove(uuid)) {
            SyncSkinVariantS2C.broadcast(player, "");
        }
    }

    @Override
    public boolean allowDamage(ServerPlayer player, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL)) return false;

        UUID uuid = player.getUUID();
        int dodge = dodgeTicks.getOrDefault(uuid, 0);
        int cd = dodgeCooldown.getOrDefault(uuid, 0);
        if (dodge > 0 && cd <= 0 && source.getEntity() instanceof LivingEntity attacker && attacker != player) {
            // Hyper-reflex blink sideways/back away from incoming melee threat
            ServerLevel level = player.level();
            Vec3 away = player.position().subtract(attacker.position());
            Vec3 flat = new Vec3(away.x, 0, away.z);
            Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : player.getLookAngle().scale(-1);
            Vec3 side = new Vec3(-dir.z, 0, dir.x).scale(level.random.nextBoolean() ? 1.0 : -1.0);
            Vec3 blink = dir.scale(0.65).add(side.scale(0.95)).normalize();

            Vec3 from = player.position().add(0, 0.9, 0);
            player.setDeltaMovement(blink.x * 1.15, 0.34, blink.z * 1.15);
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            dodgeCooldown.put(uuid, 12);

            SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, from, 2.4F, 0xFFFF3A48, 8, 0.0F);
            level.sendParticles(ParticleTypes.CLOUD, from.x, from.y, from.z, 10, 0.35, 0.45, 0.35, 0.08);
            level.playSound(null, from.x, from.y, from.z,
                    SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.65F, 1.85F);
            return false;
        }
        return true;
    }

    /** Called by PowerManager AttackEntityCallback hook for Black-Eye Surge melee arcs. */
    public void onMeleeAttack(ServerPlayer player, LivingEntity target) {
        if (!isSurgeActive(player.getUUID())) return;
        ServerLevel level = player.level();
        Vec3 pos = target.getBoundingBox().getCenter();
        SpawnVfxS2C.broadcastPoint(level, VfxType.SWEEP_ARC, pos, 2.8F, 0xFF28050E, 8, 0.0F);
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, pos, 2.4F, 0xFFCC1133, 8, 0.05F);
        level.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y, pos.z, 8, 0.35, 0.35, 0.35, 0.12);
        level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 8, 0.3, 0.3, 0.3, 0.16);
    }

    @Override
    public void tick(ServerPlayer player) {
        UUID uuid = player.getUUID();
        ServerLevel level = player.level();

        if (player.tickCount % 20 == 0) {
            boolean surging = isSurgeActive(uuid);
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, surging ? 2 : 1, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 60, 2, true, false, true));
            if (surging) {
                player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 2, true, false, true));
            }
        }

        // Smooth wall-climbing when pushing horizontally against a solid block
        if (player.horizontalCollision && !player.onGround() && !player.isShiftKeyDown()
                && !player.getAbilities().flying && player.getLookAngle().y > -0.65) {
            Vec3 vel = player.getDeltaMovement();
            double climbY = Math.max(vel.y, 0.24);
            player.setDeltaMovement(vel.x, climbY, vel.z);
            player.resetFallDistance();
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }

        // Black-Eye Surge timer + dark tendril particles around eyes & shoulders
        Integer surge = surgeTicks.get(uuid);
        if (surge != null) {
            if (player.tickCount % 2 == 0) {
                Vec3 eye = player.getEyePosition();
                Vec3 look = player.getLookAngle().normalize();
                Vec3 right = look.cross(new Vec3(0, 1, 0));
                if (right.lengthSqr() > 1.0E-4) right = right.normalize();
                else right = new Vec3(1, 0, 0);
                // Eye wisps
                Vec3 eyeFront = eye.add(look.scale(0.28));
                level.sendParticles(ParticleTypes.SQUID_INK, eyeFront.x, eyeFront.y, eyeFront.z, 2, 0.16, 0.05, 0.16, 0.01);
                // Shoulder dark tendrils
                Vec3 shoulder = player.position().add(0, player.getBbHeight() * 0.78, 0);
                level.sendParticles(ParticleTypes.ASH, shoulder.x + right.x * 0.35, shoulder.y, shoulder.z + right.z * 0.35, 2, 0.12, 0.12, 0.12, 0.02);
                level.sendParticles(ParticleTypes.ASH, shoulder.x - right.x * 0.35, shoulder.y, shoulder.z - right.z * 0.35, 2, 0.12, 0.12, 0.12, 0.02);
                if (player.tickCount % 6 == 0) {
                    level.sendParticles(ParticleTypes.CRIMSON_SPORE, shoulder.x, shoulder.y, shoulder.z, 3, 0.28, 0.22, 0.28, 0.02);
                }
            }
            if (surge <= 1) {
                surgeTicks.remove(uuid);
                if (activeBlackEyes.remove(uuid)) {
                    SyncSkinVariantS2C.broadcast(player, "");
                }
                player.displayClientMessage(Component.translatable("message.doomsdayheroes.surge_end"), true);
            } else {
                surgeTicks.put(uuid, surge - 1);
            }
        }

        // Spider-Sense Dodge timer + threat glowing highlights
        Integer dodge = dodgeTicks.get(uuid);
        if (dodge != null) {
            if (player.tickCount % 10 == 0) {
                for (LivingEntity threat : level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(14.0), e -> e != player && e.isAlive())) {
                    threat.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, true, false, false));
                }
            }
            if (dodge <= 1) dodgeTicks.remove(uuid);
            else dodgeTicks.put(uuid, dodge - 1);
        }

        Integer cd = dodgeCooldown.get(uuid);
        if (cd != null) {
            if (cd <= 1) dodgeCooldown.remove(uuid);
            else dodgeCooldown.put(uuid, cd - 1);
        }

        // Staggered web-snare globs
        List<SnareBurst> bursts = pendingSnares.get(uuid);
        if (bursts != null) {
            bursts.removeIf(b -> {
                if (--b.delay <= 0) {
                    fireWebGlob(player, b.yawOffset, b.power, b.surging);
                    return true;
                }
                return false;
            });
            if (bursts.isEmpty()) pendingSnares.remove(uuid);
        }
    }

    private void fireWebGlob(ServerPlayer player, float yawOffset, float power, boolean surging) {
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 baseLook = player.getLookAngle().normalize();
        double rad = Math.toRadians(yawOffset);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        Vec3 dir = new Vec3(
                baseLook.x * cos - baseLook.z * sin,
                baseLook.y,
                baseLook.x * sin + baseLook.z * cos).normalize();

        double range = 40.0;
        Vec3 maxEnd = eye.add(dir.scale(range));
        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player, eye.add(dir.scale(0.6)), end,
                new AABB(eye, end).inflate(1.1),
                e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                eye.distanceToSqr(end));
        Vec3 impact = entityHit != null ? entityHit.getEntity().position().add(0, 0.8, 0) : end;

        int webColor = surging ? 0xFFE6E6F2 : 0xFFFFFFFF;
        SpawnVfxS2C.broadcast(level, VfxType.ELASTIC_TETHER,
                eye.subtract(0, 0.25, 0), impact, 0.14F, webColor, 8, 0.0F, player.getId());
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, impact, 3.0F, webColor, 10, 0.0F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, impact.x, impact.y, impact.z, 10, 0.5, 0.4, 0.5, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LLAMA_SPIT, SoundSource.PLAYERS, 0.8F, 1.55F);

        double pullSpeed = surging ? 1.1 : 0.72;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(impact, impact).inflate(3.4), e -> e != player && e.isAlive())) {
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 9, false, true, true));
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1, false, true, true));
            hurtMagicIgnoreInvuln(level, victim, player, (surging ? 22.0F : 16.0F) * power);
            if (victim.getBbWidth() <= 1.4F && victim.getBbHeight() <= 2.8F) {
                Vec3 toPlayer = player.position().add(0, 0.6, 0).subtract(victim.position());
                if (toPlayer.lengthSqr() > 4.0) {
                    Vec3 pull = toPlayer.normalize().scale(pullSpeed);
                    victim.setDeltaMovement(pull.x, Math.max(0.26, pull.y * 0.45 + 0.18), pull.z);
                    victim.hurtMarked = true;
                    if (victim instanceof ServerPlayer sp) {
                        sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                    }
                }
            }
        }
    }

    private static void hurtMagicIgnoreInvuln(ServerLevel level, LivingEntity victim, ServerPlayer caster, float damage) {
        int saved = victim.invulnerableTime;
        victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), damage);
        victim.invulnerableTime = Math.max(saved, victim.invulnerableTime);
    }

    private static final class SnareBurst {
        int delay;
        final float yawOffset;
        final float power;
        final boolean surging;

        SnareBurst(int delay, float yawOffset, float power, boolean surging) {
            this.delay = delay;
            this.yawOffset = yawOffset;
            this.power = power;
            this.surging = surging;
        }
    }

    private final class WebZip implements Ability {
        private static final Identifier A_ID = DoomsdayHeroes.id("spider_web_zip");
        @Override public Identifier id() { return A_ID; }
        @Override public int energyCost() { return 8; }
        @Override public int cooldownTicks() { return 18; }
        @Override public int instabilityGain() { return 4; }

        @Override
        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            boolean surging = isSurgeActive(player.getUUID());
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 maxEnd = eye.add(look.scale(56.0));

            BlockHitResult blockHit = level.clip(new ClipContext(
                    eye, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    player, eye.add(look.scale(0.6)), traceEnd,
                    new AABB(eye, traceEnd).inflate(1.3),
                    e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    eye.distanceToSqr(traceEnd));
            Vec3 anchor = entityHit != null ? entityHit.getEntity().position().add(0, 1.0, 0) : traceEnd;
            if (blockHit.getType() == HitResult.Type.MISS && entityHit == null) {
                // Air swing point slightly upward so web-swing always arcs forward cleanly
                anchor = eye.add(look.scale(34.0)).add(0, 9.0, 0);
            }

            Vec3 diff = anchor.subtract(eye);
            Vec3 dir = diff.lengthSqr() > 1.0E-4 ? diff.normalize() : look;
            double speed = (surging ? 2.85 : 2.25) * Math.min(1.25, 0.92 + power * 0.14);
            player.setDeltaMovement(dir.x * speed, Math.max(dir.y * speed + 0.34, 0.48), dir.z * speed);
            player.resetFallDistance();
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));

            int lineColor = surging ? 0xFFDCDCE8 : 0xFFFFFFFF;
            SpawnVfxS2C.broadcast(level, VfxType.ELASTIC_TETHER,
                    eye.subtract(0, 0.25, 0), anchor, 0.16F, lineColor, 12, 0.0F, player.getId());
            SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, anchor, 1.8F, lineColor, 8, 0.0F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.9F, 1.6F);
            return true;
        }
    }

    private final class WebSnareBarrage implements Ability {
        private static final Identifier A_ID = DoomsdayHeroes.id("spider_web_snare");
        @Override public Identifier id() { return A_ID; }
        @Override public int energyCost() { return 16; }
        @Override public int cooldownTicks() { return 55; }
        @Override public int instabilityGain() { return 7; }

        @Override
        public boolean activate(ServerPlayer player, float power) {
            boolean surging = isSurgeActive(player.getUUID());
            List<SnareBurst> list = pendingSnares.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());
            list.add(new SnareBurst(1, 0.0F, power, surging));
            list.add(new SnareBurst(4, -7.5F, power, surging));
            list.add(new SnareBurst(7, 7.5F, power, surging));
            return true;
        }
    }

    private final class SpiderSenseDodge implements Ability {
        private static final Identifier A_ID = DoomsdayHeroes.id("spider_sense_dodge");
        @Override public Identifier id() { return A_ID; }
        @Override public int energyCost() { return 18; }
        @Override public int cooldownTicks() { return 110; }
        @Override public int instabilityGain() { return 6; }

        @Override
        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            dodgeTicks.put(player.getUUID(), 60); // 3 seconds
            Vec3 pos = player.position().add(0, 1.2, 0);
            SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, pos, 3.2F, 0xFFE62429, 10, 0.0F);
            for (LivingEntity threat : level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(14.0), e -> e != player && e.isAlive())) {
                threat.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false, false));
            }
            level.playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.85F, 1.9F);
            return true;
        }
    }

    private final class BlackEyeSurge implements Ability {
        private static final Identifier A_ID = DoomsdayHeroes.id("spider_black_eye_surge");
        @Override public Identifier id() { return A_ID; }
        @Override public int energyCost() { return 26; }
        @Override public int cooldownTicks() { return 220; }
        @Override public int instabilityGain() { return 14; }

        @Override
        public boolean activate(ServerPlayer player, float power) {
            UUID uuid = player.getUUID();
            ServerLevel level = player.level();
            Vec3 pos = player.position().add(0, 0.9, 0);

            // Toggle off if already surging
            if (isSurgeActive(uuid)) {
                surgeTicks.remove(uuid);
                if (activeBlackEyes.remove(uuid)) {
                    SyncSkinVariantS2C.broadcast(player, "");
                }
                player.displayClientMessage(Component.translatable("message.doomsdayheroes.surge_end"), true);
                return true;
            }

            surgeTicks.put(uuid, 240); // 12 seconds
            activeBlackEyes.add(uuid);
            SyncSkinVariantS2C.broadcast(player, BLACK_EYES_VARIANT);

            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 240, 2, true, false, true)); // Strength III
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 240, 2, true, false, true));    // Speed III
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2, true, false, true));

            SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, pos, 5.2F, 0xFF330610, 14, 0.45F);
            SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, pos, 6.0F, 0xFFE62429, 14, 0.25F);
            level.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y, pos.z, 24, 0.7, 0.7, 0.7, 0.14);
            level.playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.55F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.surge_start"), true);
            return true;
        }
    }
}
