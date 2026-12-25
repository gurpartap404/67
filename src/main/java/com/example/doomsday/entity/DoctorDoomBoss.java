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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Grand Finale boss: Doctor Doom (Doomsday Protocol).
 * Extends Evoker (uses EvokerRenderer::new cleanly in 1.21.11) with:
 *   - 480 HP, green boss bar, Fire/Fall immunity
 *   - Multi-phase dialogue callouts (Phase 1 -> Phase 2 at 50% HP -> Phase 3 at 20% HP)
 *   - Emerald Arcane Repulsor beams, Doombot reinforcements, and Doomsday Cataclysm shockwave rings
 */
public class DoctorDoomBoss extends Evoker {
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.doomsdayheroes.doctor_doom_boss"),
            BossEvent.BossBarColor.GREEN,
            BossEvent.BossBarOverlay.NOTCHED_12);

    private int phase = 1;
    private int beamCooldown = 36;
    private int cataclysmCooldown = 190;
    private String missionTag = "";

    public DoctorDoomBoss(EntityType<? extends Evoker> type, Level level) {
        super(type, level);
        this.setCustomName(Component.translatable("entity.doomsdayheroes.doctor_doom_boss"));
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
        this.xpReward = 260;
    }

    public static AttributeSupplier.Builder createDoomBossAttributes() {
        return Evoker.createAttributes()
                .add(Attributes.MAX_HEALTH, 480.0)
                .add(Attributes.ARMOR, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.FOLLOW_RANGE, 56.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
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

        // Multi-phase transitions + dramatic chat callouts
        if (phase == 1 && frac <= 0.55F) {
            phase = 2;
            broadcastLine(level, "§a§l[Doctor Doom]§r Enough games! Doombots — initiate Doomsday Protocol!");
            MissionManager.onBossPhaseChange(level, this.missionTag, 2, "DOOMSDAY PROTOCOL", "Phase 2: Doombot Reinforcements!");
            summonReinforcements(level, 3);
            castCataclysm(level, 13.0);
        } else if (phase == 2 && frac <= 0.22F) {
            phase = 3;
            broadcastLine(level, "§a§l[Doctor Doom]§r You dare push Latveria to the brink?! Kneel before DOOM!");
            MissionManager.onBossPhaseChange(level, this.missionTag, 3, "FINAL STAND", "Phase 3: Full Latverian Power!");
            this.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 1));
            castCataclysm(level, 15.0);
        }

        // Hovering green eldritch cloak aura
        if (this.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 0.9, this.getZ(), phase >= 2 ? 5 : 2, 0.5, 0.65, 0.5, 0.02);
            if (phase >= 2) {
                level.sendParticles(ParticleTypes.WITCH,
                        this.getX(), this.getY() + 1.8, this.getZ(), 2, 0.45, 0.2, 0.45, 0.01);
            }
        }

        Player target = level.getNearestPlayer(this, 52.0);
        if (target == null || !target.isAlive() || target.isCreative() || target.isSpectator()) {
            super.customServerAiStep(level);
            return;
        }

        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double desiredY = target.getY() + 2.4 + Math.sin(this.tickCount * 0.07) * 1.0;
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double hDist = Math.hypot(dx, dz);
        double vx = hDist > 13.0 ? (dx / hDist) * 0.22 : (hDist < 5.5 ? -(dx / hDist) * 0.14 : 0.0);
        double vz = hDist > 13.0 ? (dz / hDist) * 0.22 : (hDist < 5.5 ? -(dz / hDist) * 0.14 : 0.0);
        double vy = (desiredY - this.getY()) * 0.10;
        this.setDeltaMovement(vx, vy, vz);
        this.resetFallDistance();

        if (--beamCooldown <= 0) {
            beamCooldown = phase == 3 ? 24 : (phase == 2 ? 32 : 42);
            fireRepulsor(level, target);
        }

        if (--cataclysmCooldown <= 0) {
            cataclysmCooldown = phase == 3 ? 130 : 185;
            castCataclysm(level, phase == 3 ? 15.0 : 12.0);
        }
    }

    private void fireRepulsor(ServerLevel level, LivingEntity target) {
        Vec3 from = this.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        SpawnVfxS2C.broadcast(level, VfxType.ELASTIC_TETHER, from, to, 0.28F, 0xFF2EFF70, 10, 0.0F, this.getId());
        SpawnVfxS2C.broadcastPoint(level, VfxType.GREEN_SHOCKWAVE, to, 3.8F, 0xFF2EFF70, 10, 0.25F);
        target.hurtServer(level, level.damageSources().indirectMagic(this, this), phase >= 2 ? 15.0F : 11.0F);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
        level.playSound(null, from.x, from.y, from.z,
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.1F, 0.78F);
    }

    private void castCataclysm(ServerLevel level, double radius) {
        Vec3 center = this.position();
        SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, center.add(0, 1.0, 0),
                (float) radius, 0xFF2EFF70, 22, 1.2F);
        SpawnVfxS2C.broadcastPoint(level, VfxType.GREEN_SHOCKWAVE, center.add(0, 0.25, 0),
                (float) radius, 0xFF2EFF70, 20, 0.0F);
        for (int i = 0; i < 8; i++) {
            double ang = (Math.PI * 2.0 * i) / 8.0;
            Vec3 g = center.add(Math.cos(ang) * (radius * 0.7), -1.0, Math.sin(ang) * (radius * 0.7));
            SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, g.add(0, 30, 0), g,
                    0.38F, 0xFF2EFF70, 15, 0.0F, -1);
        }
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4F, 0.65F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius),
                e -> e != this && !(e instanceof DoombotEntity) && e.isAlive())) {
            victim.hurtServer(level, level.damageSources().indirectMagic(this, this), 20.0F);
            Vec3 diff = victim.position().subtract(center);
            Vec3 flat = new Vec3(diff.x, 0, diff.z);
            Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
            victim.setDeltaMovement(dir.x * 1.5, 0.8, dir.z * 1.5);
            victim.hurtMarked = true;
        }
    }

    private void summonReinforcements(ServerLevel level, int count) {
        for (int i = 0; i < count; i++) {
            DoombotEntity bot = ModEntities.DOOMBOT.create(level, EntitySpawnReason.EVENT);
            if (bot == null) continue;
            double ang = (Math.PI * 2.0 * i) / count;
            bot.setPos(this.getX() + Math.cos(ang) * 5.0, this.getY(), this.getZ() + Math.sin(ang) * 5.0);
            level.addFreshEntity(bot);
        }
    }

    private void broadcastLine(ServerLevel level, String msg) {
        Component c = Component.literal(msg);
        for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(72.0))) {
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
        this.spawnAtLocation(level, new ItemStack(ModItems.LATVERIAN_MASK));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level) {
            broadcastLine(level, "§a§l[Doctor Doom]§r Impossible... Latveria... never yields...");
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
