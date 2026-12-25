package com.example.doomsday.power;

import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.IronManKit;
import com.example.doomsday.kit.ScarletWitchKit;
import com.example.doomsday.kit.ThorKit;
import com.example.doomsday.network.BeamStateS2C;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Tracks active continuous beams server-side and broadcasts BeamStateS2C ONLY on
 * start/stop transitions. Deals smooth periodic damage every 2–4 ticks while active.
 */
public final class BeamManager {
    private static final Map<BeamKey, ActiveBeam> ACTIVE = new HashMap<>();

    private BeamManager() {}

    /** Called when client starts/stops holding a continuous primary beam key (R). */
    public static void handleClientToggle(ServerPlayer player, AbilitySlot slot, boolean active) {
        if (!active) {
            stop(player, slot);
            return;
        }
        if (!player.isAlive() || player.isSpectator() || slot != AbilitySlot.PRIMARY) return;
        Identifier kit = PowerManager.data(player).active;
        if (DoomKit.ID.equals(kit)) {
            startHeld(player, AbilitySlot.PRIMARY, 0xFF28FF65, 60.0F, 28.0F, 18.0F, 3.8);
        } else if (IronManKit.ID.equals(kit)) {
            startHeld(player, AbilitySlot.PRIMARY, 0xFF42E8FF, 55.0F, 25.0F, 12.0F, 2.5);
        } else if (ScarletWitchKit.ID.equals(kit)) {
            startHeld(player, AbilitySlot.PRIMARY, 0xFFFF1845, 58.0F, 32.0F, 20.0F, 4.0);
        }
    }

    public static void startHeld(ServerPlayer player, AbilitySlot slot, int colorHex, float range,
                                 float directDamage, float splashDamage, double splashRadius) {
        BeamKey key = new BeamKey(player.getUUID(), slot);
        if (ACTIVE.containsKey(key)) return;
        ActiveBeam beam = new ActiveBeam(slot, colorHex, range, -1, directDamage, splashDamage, splashRadius, false);
        ACTIVE.put(key, beam);
        BeamStateS2C.broadcast(player.level(), player, slot, true, colorHex, range);
    }

    public static void startTimed(ServerPlayer player, AbilitySlot slot, int colorHex, float range,
                                  int durationTicks, float lineDamage, double halfWidth, boolean lightningStyle) {
        BeamKey key = new BeamKey(player.getUUID(), slot);
        ActiveBeam beam = new ActiveBeam(slot, colorHex, range, durationTicks, lineDamage, lineDamage, halfWidth, lightningStyle);
        ACTIVE.put(key, beam);
        BeamStateS2C.broadcast(player.level(), player, slot, true, colorHex, range);
    }

    public static void stop(ServerPlayer player, AbilitySlot slot) {
        BeamKey key = new BeamKey(player.getUUID(), slot);
        ActiveBeam removed = ACTIVE.remove(key);
        if (removed != null) {
            BeamStateS2C.broadcast(player.level(), player, slot, false, removed.colorHex, removed.range);
        }
    }

    public static void stopAll(ServerPlayer player) {
        UUID uuid = player.getUUID();
        Iterator<Map.Entry<BeamKey, ActiveBeam>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BeamKey, ActiveBeam> entry = it.next();
            if (entry.getKey().playerId.equals(uuid)) {
                ActiveBeam b = entry.getValue();
                it.remove();
                BeamStateS2C.broadcast(player.level(), player, b.slot, false, b.colorHex, b.range);
            }
        }
    }

    public static void sendAllActiveTo(ServerPlayer viewer) {
        if (viewer.level().getServer() == null || !ServerPlayNetworking.canSend(viewer, BeamStateS2C.TYPE)) return;
        for (Map.Entry<BeamKey, ActiveBeam> entry : ACTIVE.entrySet()) {
            ServerPlayer src = viewer.level().getServer().getPlayerList().getPlayer(entry.getKey().playerId);
            if (src != null && src.level() == viewer.level()) {
                ActiveBeam b = entry.getValue();
                ServerPlayNetworking.send(viewer, new BeamStateS2C(src.getId(), b.slot, true, b.colorHex, b.range));
            }
        }
    }

    public static void tick(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (!player.isAlive() || player.isSpectator()) {
            stopAll(player);
            return;
        }
        Identifier activeKit = PowerManager.data(player).active;
        Iterator<Map.Entry<BeamKey, ActiveBeam>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BeamKey, ActiveBeam> entry = it.next();
            if (!entry.getKey().playerId.equals(uuid)) continue;
            ActiveBeam beam = entry.getValue();

            // Safety cancel if player switched away from the hero owning this beam
            boolean valid = (beam.slot == AbilitySlot.PRIMARY && (DoomKit.ID.equals(activeKit) || IronManKit.ID.equals(activeKit) || ScarletWitchKit.ID.equals(activeKit)))
                    || (beam.slot == AbilitySlot.QUATERNARY && (IronManKit.ID.equals(activeKit) || ThorKit.ID.equals(activeKit)));
            if (!valid) {
                it.remove();
                BeamStateS2C.broadcast(player.level(), player, beam.slot, false, beam.colorHex, beam.range);
                continue;
            }

            beam.ageTicks++;
            if (beam.slot == AbilitySlot.PRIMARY) {
                if (beam.ageTicks % 2 == 0) {
                    applyPrimaryBeamDamage(player, beam, activeKit);
                }
            } else {
                // Timed piercing ultimate beam (Unibeam / God-Blast)
                if (beam.ageTicks % 3 == 0) {
                    applyPiercingBeamDamage(player, beam);
                }
            }

            if (beam.remainingTicks > 0) {
                beam.remainingTicks--;
                if (beam.remainingTicks == 0) {
                    it.remove();
                    BeamStateS2C.broadcast(player.level(), player, beam.slot, false, beam.colorHex, beam.range);
                }
            }
        }
    }

    private static void applyPrimaryBeamDamage(ServerPlayer player, ActiveBeam beam, Identifier activeKit) {
        ServerLevel level = player.level();
        float power = PowerManager.data(player).instability >= PowerManager.HIGH_INSTABILITY ? 1.5F : 1.0F;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = eye.add(look.scale(beam.range));

        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player, eye.add(look.scale(0.6)), traceEnd,
                new AABB(eye, traceEnd).inflate(1.3),
                e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                eye.distanceToSqr(traceEnd));
        Vec3 impact = entityHit != null ? entityHit.getEntity().position().add(0, 0.7, 0) : traceEnd;

        boolean isDoom = DoomKit.ID.equals(activeKit);
        boolean isScarlet = ScarletWitchKit.ID.equals(activeKit);
        if (isDoom) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, impact.x, impact.y, impact.z, 4, 0.35, 0.35, 0.35, 0.08);
            level.sendParticles(ParticleTypes.WITCH, impact.x, impact.y, impact.z, 3, 0.3, 0.3, 0.3, 0.06);
        } else if (isScarlet) {
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, impact.x, impact.y, impact.z, 5, 0.35, 0.35, 0.35, 0.06);
            level.sendParticles(ParticleTypes.WITCH, impact.x, impact.y, impact.z, 3, 0.25, 0.25, 0.25, 0.05);
        } else {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z, 4, 0.3, 0.3, 0.3, 0.12);
            level.sendParticles(ParticleTypes.END_ROD, impact.x, impact.y, impact.z, 1, 0.18, 0.18, 0.18, 0.04);
        }

        if (beam.ageTicks % 6 == 0) {
            if (isDoom) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.48F, 1.25F);
            } else if (isScarlet) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.52F, 0.85F);
            } else {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.42F, 1.85F);
            }
        }

        LivingEntity direct = entityHit != null && entityHit.getEntity() instanceof LivingEntity le && le != player ? le : null;
        if (direct != null && direct.isAlive()) {
            hurtMagic(level, direct, player, beam.directDamage * power);
            knockbackFrom(direct, eye, isDoom ? 0.7 : 0.6, 0.2);
        }

        float splash = beam.splashDamage * power;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(impact, impact).inflate(beam.splashRadius), e -> e != player && e != direct && e.isAlive())) {
            hurtMagic(level, victim, player, splash);
            knockbackFrom(victim, impact, isDoom ? 0.55 : 0.4, 0.16);
        }
    }

    private static void applyPiercingBeamDamage(ServerPlayer player, ActiveBeam beam) {
        ServerLevel level = player.level();
        float power = PowerManager.data(player).instability >= PowerManager.HIGH_INSTABILITY ? 1.5F : 1.0F;
        Vec3 chest = player.position().add(0, player.getBbHeight() * 0.68, 0);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = chest.add(look.scale(beam.range));

        // Deal scaled tick pulse damage while keeping the huge cinematic punch on first tick
        float damage = (beam.ageTicks <= 3 ? beam.directDamage : beam.directDamage * 0.28F) * power;
        double hw = beam.splashRadius;
        AABB corridor = new AABB(chest, end).inflate(hw);
        Set<UUID> hitNow = new HashSet<>();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, corridor, e -> e != player && e.isAlive())) {
            Vec3 toVictim = victim.getBoundingBox().getCenter().subtract(chest);
            double proj = toVictim.dot(look);
            if (proj < 0 || proj > beam.range) continue;
            Vec3 closest = chest.add(look.scale(proj));
            if (victim.getBoundingBox().getCenter().distanceToSqr(closest) > hw * hw) continue;
            if (hitNow.add(victim.getUUID())) {
                hurtMagic(level, victim, player, damage);
                victim.setDeltaMovement(look.scale(1.45).add(0, 0.42, 0));
                victim.hurtMarked = true;
                if (victim instanceof ServerPlayer sp) {
                    sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                }
            }
        }

        if (beam.lightningStyle && beam.ageTicks % 6 == 0) {
            double dist = 12.0 + level.random.nextDouble() * Math.min(28.0, beam.range - 14.0);
            Vec3 p = chest.add(look.scale(dist));
            SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, p.add(0, 22, 0), p,
                    0.26F, beam.colorHex, 8, 0.0F, -1);
        }
    }

    private static void hurtMagic(ServerLevel level, LivingEntity victim, ServerPlayer caster, float damage) {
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

    private record BeamKey(UUID playerId, AbilitySlot slot) {}

    private static final class ActiveBeam {
        final AbilitySlot slot;
        final int colorHex;
        final float range;
        int remainingTicks;
        final float directDamage;
        final float splashDamage;
        final double splashRadius;
        final boolean lightningStyle;
        int ageTicks = 0;

        ActiveBeam(AbilitySlot slot, int colorHex, float range, int remainingTicks,
                   float directDamage, float splashDamage, double splashRadius, boolean lightningStyle) {
            this.slot = slot;
            this.colorHex = colorHex;
            this.range = range;
            this.remainingTicks = remainingTicks;
            this.directDamage = directDamage;
            this.splashDamage = splashDamage;
            this.splashRadius = splashRadius;
            this.lightningStyle = lightningStyle;
        }
    }
}
