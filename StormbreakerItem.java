package com.example.doomsday.item;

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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class StormbreakerItem extends ArtifactItem {
    private static final float THUNDER_SPARK_DAMAGE = 10.0F;
    private static final double LIGHTNING_RANGE = 64.0;
    private static final double LIGHTNING_RADIUS = 4.5;
    private static final float LIGHTNING_DAMAGE = 32.0F;
    private static final int LIGHTNING_COOLDOWN_TICKS = 12;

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
                if (summonCrosshairLightning(serverPlayer)) {
                    serverPlayer.getCooldowns().addCooldown(stack, LIGHTNING_COOLDOWN_TICKS);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean summonCrosshairLightning(ServerPlayer player) {
        ServerLevel level = player.level();
        Vec3 start = player.getEyePosition();
        HitResult blockHit = player.pick(LIGHTNING_RANGE, 1.0F, false);
        Vec3 end = blockHit.getType() == HitResult.Type.MISS
                ? start.add(player.getLookAngle().scale(LIGHTNING_RANGE))
                : blockHit.getLocation();

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player, start, end,
                new AABB(start, end).inflate(1.5),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                start.distanceToSqr(end));

        if (entityHit == null && blockHit.getType() == HitResult.Type.MISS) {
            return false;
        }

        Vec3 target = entityHit != null ? entityHit.getEntity().position() : blockHit.getLocation();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(target);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }

        level.sendParticles(ParticleTypes.EXPLOSION, target.x, target.y + 0.5, target.z, 3, 0.7, 0.3, 0.7, 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.x, target.y + 0.8, target.z, 40, 1.6, 1.2, 1.6, 0.28);
        level.playSound(null, target.x, target.y, target.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F, 0.95F);
        level.playSound(null, target.x, target.y, target.z,
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.9F, 1.1F);
        level.playSound(null, target.x, target.y, target.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F, 1.25F);

        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(target, target).inflate(LIGHTNING_RADIUS), e -> e != player && e.isAlive())) {
            int savedInvuln = victim.invulnerableTime;
            victim.invulnerableTime = 0;
            victim.hurtServer(level, level.damageSources().indirectMagic(bolt != null ? bolt : player, player), LIGHTNING_DAMAGE);
            victim.invulnerableTime = Math.max(savedInvuln, victim.invulnerableTime);

            Vec3 diff = victim.position().subtract(target);
            Vec3 flat = new Vec3(diff.x, 0, diff.z);
            Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
            victim.setDeltaMovement(dir.x * 1.25, Math.max(victim.getDeltaMovement().y, 0.55), dir.z * 1.25);
            victim.hurtMarked = true;
            if (victim instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            }
        }
        return true;
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.isAlive() || !(attacker.level() instanceof ServerLevel level)) return;

        // Briefly clear post-melee invulnerability so the bonus thunder-spark magic hit always registers
        int savedInvuln = target.invulnerableTime;
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().indirectMagic(attacker, attacker), THUNDER_SPARK_DAMAGE);
        target.invulnerableTime = Math.max(savedInvuln, target.invulnerableTime);

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(),
                24, 0.45, 0.55, 0.45, 0.22);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.65F, 1.3F);
    }

    @Override
    protected void onUnlocked(ServerPlayer player, HeroKit kit) {
        ServerLevel level = player.level();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(player.position());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getY() + 1.0, player.getZ(),
                28, 0.7, 0.9, 0.7, 0.24);
    }
}
