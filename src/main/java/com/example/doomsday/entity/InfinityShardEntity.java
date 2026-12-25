package com.example.doomsday.entity;

import com.example.doomsday.item.ModItems;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import com.example.doomsday.world.ReputationData;
import com.example.doomsday.world.WorldEventManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Floating collectible Infinity Shard / Stark Data Core (IDs 0..15).
 * Rendered client-side with smooth bobbing and dual-axis crystal rotation.
 */
public class InfinityShardEntity extends ThrowableItemProjectile {
    private static final Pattern ID_PATTERN = Pattern.compile("#(\\d+)");

    private int shardId = 0;
    private boolean initializedFromName = false;

    public InfinityShardEntity(EntityType<? extends InfinityShardEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setInvulnerable(true);
        this.setItem(new ItemStack(ModItems.COSMIC_STONE));
        this.setCustomNameVisible(true);
        this.setCustomName(Component.literal("§d✦ §fData Core #1"));
    }

    public void configureShard(int id) {
        this.shardId = Math.max(0, Math.min(ReputationData.TOTAL_SHARDS - 1, id));
        this.initializedFromName = true;
        this.setItem(new ItemStack(this.shardId % 2 == 0 ? ModItems.COSMIC_STONE : ModItems.PSIONIC_CORE));
        this.setCustomName(Component.literal((this.shardId % 2 == 0 ? "§d✦ §fInfinity Shard #" : "§b◆ §fData Core #") + (this.shardId + 1)));
        this.setCustomNameVisible(true);
    }

    public int getShardId() {
        ensureShardId();
        return shardId;
    }

    private void ensureShardId() {
        if (initializedFromName) return;
        initializedFromName = true;
        Component name = this.getCustomName();
        if (name != null) {
            Matcher m = ID_PATTERN.matcher(name.getString());
            if (m.find()) {
                try {
                    int parsed = Integer.parseInt(m.group(1)) - 1;
                    this.shardId = Math.max(0, Math.min(ReputationData.TOTAL_SHARDS - 1, parsed));
                    return;
                } catch (NumberFormatException ignored) {}
            }
        }
        this.shardId = Math.abs((int) (Math.round(this.getX()) * 31 + Math.round(this.getZ()) * 17)) % ReputationData.TOTAL_SHARDS;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.COSMIC_STONE;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        this.setDeltaMovement(0, 0, 0);
        this.baseTick();
        if (!(this.level() instanceof ServerLevel level)) return;

        ensureShardId();

        if (this.tickCount % 5 == 0) {
            level.sendParticles(this.shardId % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                    this.getX(), this.getY() + 0.35, this.getZ(), 1, 0.2, 0.25, 0.2, 0.01);
        }
        if (this.tickCount % 45 == 0) {
            int color = this.shardId % 2 == 0 ? 0xFFD25CFF : 0xFF42E8FF;
            SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, this.position().add(0, 0.25, 0), 1.6F, color, 14, 0.0F);
        }

        // Collect when a player swings/flies/walks close
        AABB pickupBox = this.getBoundingBox().inflate(2.2);
        for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, pickupBox, ServerPlayer::isAlive)) {
            if (WorldEventManager.collectShard(sp, this.shardId, this.position())) {
                this.discard();
                return;
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }
}
