package com.example.doomsday.entity;

import com.example.doomsday.item.ModItems;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Loyalty-trident style throwable Stormbreaker projectile:
 * flies straight and fast, deals 38 direct + lightning AoE damage on impact,
 * and returns automatically to its thrower after hitting or traveling 32 blocks.
 */
public class ThrownStormbreaker extends ThrowableItemProjectile {
    private static final double MAX_TRAVEL_DISTANCE = 32.0;
    private static final float DIRECT_DAMAGE = 38.0F;
    private static final float SPLASH_DAMAGE = 26.0F;
    private static final double SPLASH_RADIUS = 3.8;
    private static final double RETURN_SPEED = 2.4;

    private Vec3 launchPos;
    private boolean returning;
    private boolean struck;
    private int ageTicks;

    public ThrownStormbreaker(EntityType<? extends ThrownStormbreaker> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public ThrownStormbreaker(LivingEntity owner, Level level, ItemStack stack) {
        super(ModEntities.THROWN_STORMBREAKER, owner, level, stack);
        this.setNoGravity(true);
        this.launchPos = owner.getEyePosition();
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.STORMBREAKER_SHARD;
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
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    getX(), getY(), getZ(), 4, 0.15, 0.15, 0.15, 0.08);

            if (launchPos == null) launchPos = position();

            if (!returning && (position().distanceToSqr(launchPos) >= MAX_TRAVEL_DISTANCE * MAX_TRAVEL_DISTANCE
                    || ageTicks >= 24)) {
                startReturning();
            }

            if (returning) {
                if (owner == null || !owner.isAlive() || ageTicks > 140) {
                    discard();
                    return;
                }
                Vec3 target = owner.getEyePosition().subtract(0, 0.35, 0);
                Vec3 toOwner = target.subtract(position());
                double dist = toOwner.length();
                if (dist <= 2.4) {
                    serverLevel.playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                            SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.9F, 1.15F);
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                            owner.getX(), owner.getY() + 1.0, owner.getZ(),
                            12, 0.35, 0.35, 0.35, 0.15);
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
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, getX(), getY(), getZ(),
                    SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.7F, 1.6F);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (returning) return;
        Entity target = result.getEntity();
        Entity owner = getOwner();
        if (target == owner) return;

        if (level() instanceof ServerLevel level) {
            Vec3 hitPos = target.position();
            if (target instanceof LivingEntity living && living.isAlive()) {
                int saved = living.invulnerableTime;
                living.invulnerableTime = 0;
                living.hurtServer(level, level.damageSources().indirectMagic(this, owner), DIRECT_DAMAGE);
                living.invulnerableTime = Math.max(saved, living.invulnerableTime);
            }
            if (!struck) {
                struck = true;
                summonImpactLightning(level, hitPos, owner, target);
            }
            startReturning();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (returning) return;
        if (level() instanceof ServerLevel level) {
            if (!struck) {
                struck = true;
                summonImpactLightning(level, result.getLocation(), getOwner(), null);
            }
            startReturning();
        }
    }

    private void summonImpactLightning(ServerLevel level, Vec3 pos, Entity owner, Entity directHit) {
        Vec3 skyTop = pos.add(
                (level.random.nextDouble() - 0.5) * 4.0,
                26.0 + level.random.nextDouble() * 6.0,
                (level.random.nextDouble() - 0.5) * 4.0);
        SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, skyTop, pos,
                0.34F, 0xFF55C8FF, 11, 0.30F, -1);
        SpawnVfxS2C.broadcastPoint(level, VfxType.LIGHTNING_RING, pos.add(0, 0.14, 0),
                (float) SPLASH_RADIUS, 0xFF5CCEFF, 12, 0.0F);

        level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y + 0.5, pos.z, 3, 0.6, 0.3, 0.6, 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 0.7, pos.z, 22, 1.3, 0.9, 1.3, 0.24);
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.75F, 1.15F);

        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(pos, pos).inflate(SPLASH_RADIUS), e -> e != owner && e != directHit && e.isAlive())) {
            int saved = victim.invulnerableTime;
            victim.invulnerableTime = 0;
            victim.hurtServer(level, level.damageSources().indirectMagic(this, owner), SPLASH_DAMAGE);
            victim.invulnerableTime = Math.max(saved, victim.invulnerableTime);

            Vec3 diff = victim.position().subtract(pos);
            Vec3 flat = new Vec3(diff.x, 0, diff.z);
            Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
            victim.setDeltaMovement(dir.x * 1.15, Math.max(victim.getDeltaMovement().y, 0.55), dir.z * 1.15);
            victim.hurtMarked = true;
            if (victim instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            }
        }
    }
}
