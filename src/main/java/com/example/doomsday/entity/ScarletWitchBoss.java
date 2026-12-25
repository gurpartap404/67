package com.example.doomsday.entity;

import com.example.doomsday.item.ModItems;
import com.example.doomsday.mission.MissionManager;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Spawnable Scarlet Witch boss (/doom boss scarlet_witch & Mission 1: Chaos at the Shrine).
 * Features 2 combat phases, hovering crimson crown particles, chaos bolts, telekinetic slams,
 * Reality Collapse bursts, and Story Mode dialogue callouts.
 */
public class ScarletWitchBoss extends Witch {
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.doomsdayheroes.scarlet_witch_boss"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_10);

    private int phase = 1;
    private int attackCooldown = 30;
    private int collapseCooldown = 180;
    private String missionTag = "";

    public ScarletWitchBoss(EntityType<? extends Witch> type, Level level) {
        super(type, level);
        this.setCustomName(Component.translatable("entity.doomsdayheroes.scarlet_witch_boss"));
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
        this.xpReward = 140;
    }

    public static AttributeSupplier.Builder createBossAttributes() {
        return Witch.createAttributes()
                .add(Attributes.MAX_HEALTH, 280.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85);
    }

    public void setMissionTag(String tag) {
        this.missionTag = tag == null ? "" : tag;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        float frac = Math.max(0.0F, this.getHealth() / this.getMaxHealth());
        this.bossEvent.setProgress(frac);

        // Phase 2 transition at 50% HP
        if (phase == 1 && frac <= 0.50F) {
            phase = 2;
            broadcastLine(level, "§c§l[Scarlet Witch]§r No more holding back! Feel the weight of Chaos!");
            MissionManager.onBossPhaseChange(level, this.missionTag, 2, "CHAOS AT THE SHRINE", "Phase 2: The Crimson Crown Awakens!");
            castRealityCollapse(level);
        }

        // Hovering crimson aura + Phase 2 rotating crimson crown above head
        if (this.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.CRIMSON_SPORE,
                    this.getX(), this.getY() + 1.1, this.getZ(), phase == 2 ? 6 : 3, 0.45, 0.55, 0.45, 0.02);
            double crownY = this.getY() + 2.35;
            double crownR = phase == 2 ? 1.05 : 0.72;
            int pts = phase == 2 ? 6 : 4;
            for (int i = 0; i < pts; i++) {
                double a = (this.tickCount * 0.14) + (Math.PI * 2.0 * i) / pts;
                level.sendParticles(phase == 2 ? ParticleTypes.END_ROD : ParticleTypes.WITCH,
                        this.getX() + Math.cos(a) * crownR, crownY, this.getZ() + Math.sin(a) * crownR,
                        1, 0.02, 0.02, 0.02, 0.0);
            }
        }

        Player target = level.getNearestPlayer(this, 42.0);
        if (target == null || !target.isAlive() || target.isCreative() || target.isSpectator()) {
            super.customServerAiStep(level);
            return;
        }

        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double desiredY = target.getY() + (phase == 2 ? 4.2 : 3.2) + Math.sin(this.tickCount * 0.08) * 1.1;
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double horizDist = Math.hypot(dx, dz);
        double vx = horizDist > 12.0 ? (dx / horizDist) * 0.22 : (horizDist < 6.0 ? -(dx / horizDist) * 0.14 : 0.0);
        double vz = horizDist > 12.0 ? (dz / horizDist) * 0.22 : (horizDist < 6.0 ? -(dz / horizDist) * 0.14 : 0.0);
        double vy = (desiredY - this.getY()) * 0.10;
        this.setDeltaMovement(vx, vy, vz);
        this.resetFallDistance();

        if (--attackCooldown <= 0) {
            attackCooldown = phase == 2 ? 28 : 42;
            fireChaosBolt(level, target);
        }

        if (--collapseCooldown <= 0) {
            collapseCooldown = phase == 2 ? 145 : 210;
            castRealityCollapse(level);
        }
    }

    private void fireChaosBolt(ServerLevel level, LivingEntity target) {
        Vec3 from = this.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        SpawnVfxS2C.broadcast(level, VfxType.ELASTIC_TETHER, from, to, phase == 2 ? 0.28F : 0.22F, 0xFFFF1845, 10, 0.0F, this.getId());
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, to, 3.2F, 0xFFFF1845, 10, 0.0F);
        target.hurtServer(level, level.damageSources().indirectMagic(this, this), phase == 2 ? 15.0F : 12.0F);
        target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, phase == 2 ? 24 : 16, 1));
        level.playSound(null, from.x, from.y, from.z,
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 0.85F);
    }

    private void castRealityCollapse(ServerLevel level) {
        Vec3 center = this.position();
        double rad = phase == 2 ? 13.0 : 11.0;
        SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, center.add(0, 1.0, 0),
                (float) rad, 0xFFFF1845, 20, 1.1F);
        SpawnVfxS2C.broadcastPoint(level, VfxType.LIGHTNING_RING, center.add(0, 0.2, 0),
                (float) rad, 0xFFFF2450, 18, 0.0F);
        int bolts = phase == 2 ? 8 : 6;
        for (int i = 0; i < bolts; i++) {
            double ang = (Math.PI * 2.0 * i) / bolts;
            Vec3 g = center.add(Math.cos(ang) * 8.0, -2.0, Math.sin(ang) * 8.0);
            SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, g.add(0, 26, 0), g,
                    0.34F, 0xFFFF1845, 14, 0.0F, -1);
        }
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 0.9F, 0.95F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(rad), e -> e != this && e.isAlive())) {
            victim.hurtServer(level, level.damageSources().indirectMagic(this, this), phase == 2 ? 22.0F : 18.0F);
            Vec3 diff = victim.position().subtract(center);
            Vec3 flat = new Vec3(diff.x, 0, diff.z);
            Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
            victim.setDeltaMovement(dir.x * 1.4, 0.72, dir.z * 1.4);
            victim.hurtMarked = true;
        }
    }

    private void broadcastLine(ServerLevel level, String msg) {
        Component c = Component.literal(msg);
        for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(64.0))) {
            sp.sendSystemMessage(c);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE)) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        this.spawnAtLocation(level, new ItemStack(ModItems.CHAOS_PRISM));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level) {
            broadcastLine(level, "§c§l[Scarlet Witch]§r The shrine... is silent again...");
            if (!this.missionTag.isEmpty()) {
                MissionManager.onMissionEnemyKilled(level, this.missionTag, this);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
    }
}
