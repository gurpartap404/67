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
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Armored Latverian Doombot henchman used in Shibuya Neon Crossing wave defense.
 * Can be promoted to a tough Doombot Captain / Doombot Prime mini-boss with a green boss bar.
 */
public class DoombotEntity extends Zombie {
    private boolean captain = false;
    private String missionTag = "";
    private ServerBossEvent bossEvent = null;
    private int sparkCooldown = 50;

    public DoombotEntity(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
        this.setCustomName(Component.literal("§aDoombot Unit"));
        this.setCustomNameVisible(false);
        this.setPersistenceRequired();
        equipArmor(false);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createDoombotAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 48.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 44.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45);
    }

    private void equipArmor(boolean isCaptain) {
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(isCaptain ? Items.NETHERITE_HELMET : Items.IRON_HELMET));
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(isCaptain ? Items.NETHERITE_CHESTPLATE : Items.IRON_CHESTPLATE));
        this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(isCaptain ? Items.NETHERITE_LEGGINGS : Items.IRON_LEGGINGS));
        this.setItemSlot(EquipmentSlot.FEET, new ItemStack(isCaptain ? Items.NETHERITE_BOOTS : Items.IRON_BOOTS));
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(isCaptain ? Items.DIAMOND_AXE : Items.IRON_SWORD));
        this.setDropChance(EquipmentSlot.HEAD, 0.0F);
        this.setDropChance(EquipmentSlot.CHEST, 0.0F);
        this.setDropChance(EquipmentSlot.LEGS, 0.0F);
        this.setDropChance(EquipmentSlot.FEET, 0.0F);
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public void promoteToCaptain(String title, double maxHp) {
        this.captain = true;
        this.setCustomName(Component.literal("§a§l" + title));
        this.setCustomNameVisible(true);
        equipArmor(true);
        var hp = this.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(maxHp);
        this.setHealth((float) maxHp);
        var dmg = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(12.0);
        this.xpReward = 90;
        this.bossEvent = new ServerBossEvent(
                Component.literal("§a" + title),
                BossEvent.BossBarColor.GREEN,
                BossEvent.BossBarOverlay.NOTCHED_10);
    }

    public void setMissionTag(String tag) {
        this.missionTag = tag == null ? "" : tag;
    }

    public String getMissionTag() {
        return missionTag;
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
        if (this.getTarget() instanceof ServerPlayer sp
                && com.example.doomsday.power.PowerManager.data(sp).active == null
                && this.getLastHurtByMob() != sp) {
            this.setTarget(null);
        }
        super.customServerAiStep(level);
        if (this.bossEvent != null) {
            this.bossEvent.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        }
        if (this.tickCount % 6 == 0) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 1.5, this.getZ(), 1, 0.2, 0.15, 0.2, 0.01);
        }
        if (this.captain && --sparkCooldown <= 0 && this.getTarget() != null && this.getTarget().isAlive()) {
            sparkCooldown = 65;
            Vec3 from = this.getEyePosition();
            Vec3 to = this.getTarget().getBoundingBox().getCenter();
            SpawnVfxS2C.broadcast(level, VfxType.ELASTIC_TETHER, from, to, 0.16F, 0xFF32FF72, 8, 0.0F, this.getId());
            this.getTarget().hurtServer(level, level.damageSources().indirectMagic(this, this), 9.0F);
            level.playSound(null, from.x, from.y, from.z,
                    SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.85F, 1.35F);
        }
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
