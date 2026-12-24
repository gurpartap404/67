package com.example.doomsday.item;

import com.example.doomsday.entity.ThrownStormbreaker;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import com.example.doomsday.power.HeroKit;
import com.example.doomsday.power.KitRegistry;
import com.example.doomsday.power.PowerData;
import com.example.doomsday.power.PowerManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class StormbreakerItem extends ArtifactItem {
    private static final float THUNDER_SPARK_DAMAGE = 12.0F;
    private static final double LIGHTNING_RANGE = 64.0;
    private static final double LIGHTNING_RADIUS = 4.8;
    private static final float LIGHTNING_DAMAGE = 40.0F;
    private static final int LIGHTNING_COOLDOWN_TICKS = 12;
    private static final int THROW_COOLDOWN_TICKS = 22;

    public StormbreakerItem(Properties properties) {
        // Keep the weapon in hand after unlocking/equipping Thor's kit
        super(properties, false);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HeroKit kit = KitRegistry.get(stack.get(ModItems.KIT));
        if (kit == null) return InteractionResult.PASS;

        if (player instanceof ServerPlayer serverPlayer) {
            PowerData data = PowerManager.data(serverPlayer);
            if (!kit.id().equals(data.active) || !data.unlocked.contains(kit.id())) {
                PowerManager.unlock(serverPlayer, kit);
                onUnlocked(serverPlayer, kit);
            }

            if (!serverPlayer.getCooldowns().isOnCooldown(stack)) {
                if (serverPlayer.isShiftKeyDown()) {
                    throwStormbreaker(serverPlayer, stack);
                    serverPlayer.getCooldowns().addCooldown(stack, THROW_COOLDOWN_TICKS);
                } else {
                    summonCrosshairLightning(serverPlayer);
                    serverPlayer.getCooldowns().addCooldown(stack, LIGHTNING_COOLDOWN_TICKS);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void throwStormbreaker(ServerPlayer player, ItemStack stack) {
        ServerLevel level = player.level();
        ThrownStormbreaker axe = new ThrownStormbreaker(player, level, stack.copy());
        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.1)).subtract(0, 0.1, 0);
        axe.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), player.getXRot());
        axe.setDeltaMovement(look.scale(2.5));
        axe.hurtMarked = true;
        level.addFreshEntity(axe);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.85F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                spawnPos.x, spawnPos.y, spawnPos.z, 14, 0.25, 0.25, 0.25, 0.18);
    }

    private static void summonCrosshairLightning(ServerPlayer player) {
        ServerLevel level = player.level();
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = eyePos.add(look.scale(LIGHTNING_RANGE));

        BlockHitResult blockHit = level.clip(new ClipContext(
                eyePos, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

        // Explicitly exclude the player so lightning NEVER hits our own hitbox
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player,
                eyePos.add(look.scale(0.6)),
                traceEnd,
                new AABB(eyePos, traceEnd).inflate(1.2),
                e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                eyePos.distanceToSqr(traceEnd));

        Vec3 target;
        if (entityHit != null && entityHit.getEntity() != player) {
            target = entityHit.getEntity().position();
        } else if (blockHit.getType() != HitResult.Type.MISS) {
            target = blockHit.getLocation();
        } else {
            // Looking at open sky: project 32 blocks forward straight down to the ground
            Vec3 airPoint = eyePos.add(look.scale(32.0));
            BlockHitResult groundHit = level.clip(new ClipContext(
                    airPoint, airPoint.subtract(0, 128.0, 0),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            target = groundHit.getType() != HitResult.Type.MISS ? groundHit.getLocation() : airPoint;
        }

        Vec3 skyTop = target.add(
                (level.random.nextDouble() - 0.5) * 4.0,
                28.0 + level.random.nextDouble() * 6.0,
                (level.random.nextDouble() - 0.5) * 4.0);
        SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, skyTop, target,
                0.34F, 0xFF55C8FF, 11, 0.28F, -1);
        SpawnVfxS2C.broadcastPoint(level, VfxType.LIGHTNING_RING, target.add(0, 0.15, 0),
                (float) LIGHTNING_RADIUS, 0xFF5CCEFF, 12, 0.0F);

        level.sendParticles(ParticleTypes.EXPLOSION, target.x, target.y + 0.5, target.z, 3, 0.7, 0.3, 0.7, 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.x, target.y + 0.8, target.z, 24, 1.4, 1.0, 1.4, 0.26);
        level.playSound(null, target.x, target.y, target.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 0.95F);
        level.playSound(null, target.x, target.y, target.z,
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.9F, 1.1F);
        level.playSound(null, target.x, target.y, target.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.65F, 1.2F);

        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(target, target).inflate(LIGHTNING_RADIUS), e -> e != player && e.isAlive())) {
            int savedInvuln = victim.invulnerableTime;
            victim.invulnerableTime = 0;
            victim.hurtServer(level, level.damageSources().indirectMagic(player, player), LIGHTNING_DAMAGE);
            victim.invulnerableTime = Math.max(savedInvuln, victim.invulnerableTime);

            Vec3 diff = victim.position().subtract(target);
            Vec3 flat = new Vec3(diff.x, 0, diff.z);
            Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
            victim.setDeltaMovement(dir.x * 1.4, Math.max(victim.getDeltaMovement().y, 0.65), dir.z * 1.4);
            victim.hurtMarked = true;
            if (victim instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            }
        }
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.isAlive() || !(attacker.level() instanceof ServerLevel level)) return;

        int savedInvuln = target.invulnerableTime;
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().indirectMagic(attacker, attacker), THUNDER_SPARK_DAMAGE);
        target.invulnerableTime = Math.max(savedInvuln, target.invulnerableTime);

        SpawnVfxS2C.broadcastPoint(level, VfxType.IMPACT_SPARK_BURST,
                target.position().add(0, target.getBbHeight() * 0.55, 0),
                1.6F, 0xFF66D8FF, 8, 0.0F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(),
                16, 0.45, 0.55, 0.45, 0.22);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.65F, 1.3F);
    }

    @Override
    protected void onUnlocked(ServerPlayer player, HeroKit kit) {
        ServerLevel level = player.level();
        Vec3 pos = player.position();
        SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, pos.add(0, 28, 0), pos,
                0.34F, 0xFF55C8FF, 12, 0.25F, -1);
        SpawnVfxS2C.broadcastPoint(level, VfxType.LIGHTNING_RING, pos.add(0, 0.15, 0),
                4.2F, 0xFF5CCEFF, 14, 0.0F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getY() + 1.0, player.getZ(),
                18, 0.7, 0.9, 0.7, 0.22);
    }
}
