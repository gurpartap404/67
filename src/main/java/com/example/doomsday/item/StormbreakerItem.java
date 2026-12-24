package com.example.doomsday.item;

import com.example.doomsday.power.HeroKit;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class StormbreakerItem extends ArtifactItem {
    private static final float THUNDER_SPARK_DAMAGE = 4.5F;

    public StormbreakerItem(Properties properties) {
        // Keep the weapon in hand after unlocking/equipping Thor's kit
        super(properties, false);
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
                14, 0.35, 0.45, 0.35, 0.16);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.5F, 1.4F);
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
                24, 0.6, 0.8, 0.6, 0.2);
    }
}
