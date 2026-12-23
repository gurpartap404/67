package com.example.doomsday.kit;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.power.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.*;

public class ThorKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("thor");
    private final Ability lightning = new Lightning();

    @Override
    public Identifier id() { return ID; }

    @Override
    public Ability ability(AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY ? lightning : null;
    }

    private static class Lightning implements Ability {
        private static final double RANGE = 48, RADIUS = 3;

        public Identifier id() { return DoomsdayHeroes.id("thor_lightning"); }
        public int cooldownTicks() { return 60; }
        public int energyCost() { return 30; }
        public int instabilityGain() { return 30; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 start = player.getEyePosition();
            HitResult block = player.pick(RANGE, 1.0F, false);
            Vec3 end = block.getType() == HitResult.Type.MISS
                    ? start.add(player.getLookAngle().scale(RANGE)) : block.getLocation();

            // An entity in front of the block wins
            EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, start, end,
                    new AABB(start, end).inflate(1.0),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    start.distanceToSqr(end));
            if (entity == null && block.getType() == HitResult.Type.MISS) return false;
            Vec3 target = entity != null ? entity.getEntity().position() : block.getLocation();

            // Visual-only bolt: no fires or broken builds. Damage is applied below.
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
            if (bolt == null) return false;
            bolt.snapTo(target);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(target, target).inflate(RADIUS), e -> e != player && e.isAlive())) {
                victim.hurtServer(level, level.damageSources().indirectMagic(bolt, player), 10.0F * power);
            }

            player.addEffect(new MobEffectInstance(MobEffects.HASTE, 100, 1));
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 100, 0));
            return true;
        }
    }
}
