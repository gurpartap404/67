package com.example.doomsday.entity;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hovering aerial Drone Striker / Doombot Prime for Mission 3 (Skyline Strike).
 * Flies around the upper Tokyo Tower spire and fires crisp cyan/green plasma bolts.
 */
public class DroneStrikerEntity extends Zombie {
    private boolean prime = false;
    private String missionTag = "";
    private ServerBossEvent bossEvent = null;
    private int laserCooldown = 36;

    public DroneStrikerEntity(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
        this.setCustomName(Component.literal("§bDrone Striker"));
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
        this.setNoGravity(true);
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        this.setDropChance(EquipmentSlot.HEAD, 0.0F);
        this.setDropChance(EquipmentSlot.CHEST, 0.0F);
        this.xpReward = 35;
    }

    public static AttributeSupplier.Builder createDroneAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 55.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 56.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7);
    }

    public void promoteToPrime(String title, double maxHp) {
        this.prime = true;
        this.setCustomName(Component.literal("§b§l" + title));
        this.setCustomNameVisible(true);
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        this.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        this.setDropChance(EquipmentSlot.LEGS, 0.0F);
        this.setDropChance(EquipmentSlot.FEET, 0.0F);
        var hp = this.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(maxHp);
        this.setHealth((float) maxHp);
        this.xpReward = 130;
        this.bossEvent = new ServerBossEvent(
                Component.literal("§b" + title),
                BossEvent.BossBarColor.BLUE,
                BossEvent.BossBarOverlay.NOTCHED_10);
    }

    public void setMissionTag(String tag) {
        this.missionTag = tag == null ? "" : tag;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (this.bossEvent != null) this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (this.bossEvent != null) this.bossEvent.removePlayer(player);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (this.bossEvent != null) {
            this.bossEvent.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        }

        if (this.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX(), this.getY() + 0.1, this.getZ(), 2, 0.15, 0.08, 0.15, 0.01);
        }

        Player target = level.getNearestPlayer(this, 56.0);
        if (target == null || !target.isAlive() || target.isCreative() || target.isSpectator()) {
            this.setDeltaMovement(0, Math.sin(this.tickCount * 0.1) * 0.05, 0);
            return;
        }

        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        // Smooth orbiting aerial combat stance around the target
        double orbitAngle = this.tickCount * (this.prime ? 0.04 : 0.06) + this.getId();
        double radius = this.prime ? 11.0 : 9.0;
        double desiredX = target.getX() + Math.cos(orbitAngle) * radius;
        double desiredZ = target.getZ() + Math.sin(orbitAngle) * radius;
        double desiredY = target.getY() + (this.prime ? 4.5 : 3.2) + Math.sin(this.tickCount * 0.09) * 1.4;

        Vec3 toGoal = new Vec3(desiredX - this.getX(), desiredY - this.getY(), desiredZ - this.getZ());
        this.setDeltaMovement(toGoal.scale(0.08));
        this.resetFallDistance();

        if (--laserCooldown <= 0) {
            laserCooldown = this.prime ? 28 : 44;
            fireLaser(level, target);
        }
    }

    private void fireLaser(ServerLevel level, LivingEntity target) {
        Vec3 from = this.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        int color = this.prime ? 0xFF32FF72 : 0xFF42E8FF;
        SpawnVfxS2C.broadcast(level, VfxType.ELASTIC_TETHER, from, to, this.prime ? 0.22F : 0.15F, color, 8, 0.0F, this.getId());
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, to, 2.2F, color, 7, 0.0F);
        target.hurtServer(level, level.damageSources().indirectMagic(this, this), this.prime ? 11.0F : 7.0F);
        level.playSound(null, from.x, from.y, from.z,
                SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.65F, 1.85F);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL)) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level && !this.missionTag.isEmpty()) {
            if (this.missionTag.startsWith("crime:")) {
                com.example.doomsday.world.WorldEventManager.onCrimeEnemyKilled(level, this.missionTag, this);
            } else {
                MissionManager.onMissionEnemyKilled(level, this.missionTag, this);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (this.bossEvent != null) this.bossEvent.removeAllPlayers();
    }
}
