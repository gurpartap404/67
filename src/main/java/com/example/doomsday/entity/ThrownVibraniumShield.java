package com.example.doomsday.entity;

import com.example.doomsday.item.ModItems;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Captain America's physical Vibranium Shield projectile:
 * - Flies fast straight toward the crosshair target (excluding the thrower).
 * - Ricochets off solid walls/ground using elastic reflection v' = v - 2(v·n)n.
 * - Deals 36 damage on mob hit, knocks back, and curves toward the nearest fresh
 *   living enemy within 10 blocks (up to 5 total bounces).
 * - Automatically flies smoothly back into the player's hand after max bounces or ~28 blocks.
 */
public class ThrownVibraniumShield extends ThrowableItemProjectile {
    private static final double MAX_TRAVEL_DISTANCE = 28.0;
    private static final double CHAIN_RANGE = 10.0;
    private static final int MAX_BOUNCES = 5;
    private static final float SHIELD_DAMAGE = 36.0F;
    private static final double FLY_SPEED = 2.15;
    private static final double RETURN_SPEED = 2.55;
    private static final double AIM_RANGE = 48.0;

    private final Set<UUID> hitIds = new HashSet<>();
    private Vec3 launchPos;
    private int bounces;
    private boolean returning;
    private int ageTicks;

    public ThrownVibraniumShield(EntityType<? extends ThrownVibraniumShield> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public ThrownVibraniumShield(LivingEntity owner, Level level, ItemStack stack) {
        super(ModEntities.THROWN_VIBRANIUM_SHIELD, owner, level, stack);
        this.setNoGravity(true);
        this.launchPos = owner.getEyePosition();
    }

    /** Launches a shield straight toward the player's crosshair (explicitly excluding the player). */
    public static void launchFrom(ServerPlayer player, ItemStack stack) {
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = eye.add(look.scale(AIM_RANGE));

        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player,
                eye.add(look.scale(0.6)),
                traceEnd,
                new AABB(eye, traceEnd).inflate(0.9),
                e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                eye.distanceToSqr(traceEnd));

        Vec3 aimPoint;
        if (entityHit != null && entityHit.getEntity() != player) {
            Entity t = entityHit.getEntity();
            aimPoint = t.position().add(0, t.getBbHeight() * 0.55, 0);
        } else {
            aimPoint = traceEnd;
        }

        Vec3 spawnPos = eye.add(look.scale(1.05)).subtract(0, 0.12, 0);
        Vec3 dir = aimPoint.subtract(spawnPos);
        Vec3 normalized = dir.lengthSqr() > 1.0E-4 ? dir.normalize() : look;

        ThrownVibraniumShield shield = new ThrownVibraniumShield(player, level,
                stack.isEmpty() ? new ItemStack(ModItems.VIBRANIUM_SHIELD) : stack.copy());
        shield.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), player.getXRot());
        shield.setDeltaMovement(normalized.scale(FLY_SPEED));
        shield.hurtMarked = true;
        level.addFreshEntity(shield);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.35F);
        level.sendParticles(ParticleTypes.END_ROD,
                spawnPos.x, spawnPos.y, spawnPos.z, 6, 0.15, 0.15, 0.15, 0.06);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.VIBRANIUM_SHIELD;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        ageTicks++;
        Entity owner = getOwner();

        if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    getX(), getY(), getZ(), 1, 0.08, 0.04, 0.08, 0.0);
            if (ageTicks % 2 == 0) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        getX(), getY(), getZ(), 2, 0.12, 0.05, 0.12, 0.04);
            }

            if (launchPos == null) launchPos = position();

            if (!returning) {
                double distFromLaunchSqr = position().distanceToSqr(launchPos);
                if (bounces >= MAX_BOUNCES
                        || distFromLaunchSqr >= MAX_TRAVEL_DISTANCE * MAX_TRAVEL_DISTANCE
                        || ageTicks >= 55) {
                    startReturning();
                }
            }

            if (returning) {
                if (owner == null || !owner.isAlive() || ageTicks > 160) {
                    discard();
                    return;
                }
                Vec3 target = owner.getEyePosition().subtract(0, 0.4, 0);
                Vec3 toOwner = target.subtract(position());
                double dist = toOwner.length();
                if (dist <= 2.3) {
                    serverLevel.playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                            SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.9F, 1.25F);
                    serverLevel.sendParticles(ParticleTypes.END_ROD,
                            owner.getX(), owner.getY() + 1.0, owner.getZ(),
                            8, 0.25, 0.25, 0.25, 0.08);
                    discard();
                    return;
                }
                Vec3 vel = toOwner.normalize().scale(Math.min(RETURN_SPEED, dist));
                setDeltaMovement(vel);
                setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
                hurtMarked = true;
                return;
            }
        }

        super.tick();
    }

    private void startReturning() {
        if (returning) return;
        returning = true;
        noPhysics = true;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (returning) return;
        Entity target = result.getEntity();
        Entity owner = getOwner();
        if (target == owner || !(target instanceof LivingEntity living) || !living.isAlive()) return;
        if (!hitIds.add(living.getUUID())) return;

        if (level() instanceof ServerLevel level) {
            Vec3 hitPos = living.position().add(0, living.getBbHeight() * 0.55, 0);

            int saved = living.invulnerableTime;
            living.invulnerableTime = 0;
            living.hurtServer(level, level.damageSources().indirectMagic(this, owner), SHIELD_DAMAGE);
            living.invulnerableTime = Math.max(saved, living.invulnerableTime);

            Vec3 kbDir = getDeltaMovement();
            Vec3 flat = new Vec3(kbDir.x, 0, kbDir.z);
            Vec3 push = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(0, 0, 1);
            living.setDeltaMovement(push.x * 1.15, Math.max(living.getDeltaMovement().y, 0.45), push.z * 1.15);
            living.hurtMarked = true;
            if (living instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            }

            playClangAndSparks(level, hitPos, 1.05F + bounces * 0.1F);
            bounces++;

            if (bounces >= MAX_BOUNCES) {
                startReturning();
                return;
            }

            // Curve/ricochet toward nearest other living hostile mob (falling back to any living mob)
            LivingEntity next = findNextTarget(level, hitPos, owner, true);
            if (next == null) {
                next = findNextTarget(level, hitPos, owner, false);
            }

            if (next != null) {
                Vec3 nextPos = next.position().add(0, next.getBbHeight() * 0.55, 0);
                Vec3 dir = nextPos.subtract(position());
                if (dir.lengthSqr() > 1.0E-4) {
                    setDeltaMovement(dir.normalize().scale(FLY_SPEED));
                    hurtMarked = true;
                }
            } else {
                startReturning();
            }
        }
    }

    private LivingEntity findNextTarget(ServerLevel level, Vec3 origin, Entity owner, boolean hostileOnly) {
        return level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(origin, origin).inflate(CHAIN_RANGE),
                        e -> e != owner
                                && e.isAlive()
                                && !e.isSpectator()
                                && !hitIds.contains(e.getUUID())
                                && (!hostileOnly || e instanceof Enemy))
                .stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(origin)))
                .orElse(null);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (returning) return;
        if (level() instanceof ServerLevel level) {
            Vec3 hitPos = result.getLocation();
            Direction face = result.getDirection();
            Vec3 n = face.getUnitVec3();
            Vec3 v = getDeltaMovement();
            double dot = v.dot(n);
            // Elastic reflection: v' = v - 2(v·n)n
            Vec3 reflected = v.subtract(n.scale(2.0 * dot));
            double speed = Math.max(reflected.length(), FLY_SPEED * 0.85);
            Vec3 outVel = reflected.lengthSqr() > 1.0E-4 ? reflected.normalize().scale(speed) : n.scale(FLY_SPEED);

            playClangAndSparks(level, hitPos, 0.95F + bounces * 0.08F);
            bounces++;

            if (bounces >= MAX_BOUNCES) {
                startReturning();
                return;
            }

            // Nudge slightly out along the surface normal so the next tick doesn't re-collide on the same face
            setPos(hitPos.x + n.x * 0.16, hitPos.y + n.y * 0.16, hitPos.z + n.z * 0.16);
            setDeltaMovement(outVel);
            hurtMarked = true;
        }
    }

    private void playClangAndSparks(ServerLevel level, Vec3 pos, float pitch) {
        SpawnVfxS2C.broadcastPoint(level, VfxType.IMPACT_SPARK_BURST, pos,
                1.8F, 0xFF6CC8FF, 9, 0.12F);
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.0F, pitch);
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35F, Math.min(2.0F, pitch + 0.55F));
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 6, 0.2, 0.2, 0.2, 0.12);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 10, 0.25, 0.25, 0.25, 0.18);
    }
}
