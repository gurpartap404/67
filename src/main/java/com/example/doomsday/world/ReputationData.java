package com.example.doomsday.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Per-player persistent open-world sandbox progression:
 *   - Hero Reputation / Alignment (-100 Villain/Menace .. +200 Earth's Mightiest)
 *   - Bitmask of unlocked District Fast-Travel Terminals (4 districts: bits 0..3)
 *   - Bitmask of collected Infinity Shards / Stark Data Cores (16 shards: bits 0..15)
 *   - Total dynamic street crimes stopped
 */
public class ReputationData {
    public static final int MIN_REP = -100;
    public static final int MAX_REP = 200;
    public static final int TOTAL_SHARDS = 16;

    public static final Codec<ReputationData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("reputation", 0).forGetter(d -> d.reputation),
            Codec.INT.optionalFieldOf("unlocked_terminals", 0).forGetter(d -> d.unlockedTerminalsMask),
            Codec.INT.optionalFieldOf("collected_shards", 0).forGetter(d -> d.collectedShardsMask),
            Codec.INT.optionalFieldOf("crimes_stopped", 0).forGetter(d -> d.crimesStopped)
    ).apply(i, (rep, terminals, shards, crimes) -> {
        ReputationData d = new ReputationData();
        d.reputation = Math.max(MIN_REP, Math.min(MAX_REP, rep));
        d.unlockedTerminalsMask = terminals;
        d.collectedShardsMask = shards;
        d.crimesStopped = Math.max(0, crimes);
        return d;
    }));

    public int reputation = 0;
    public int unlockedTerminalsMask = 0;
    public int collectedShardsMask = 0;
    public int crimesStopped = 0;

    public void addReputation(int delta) {
        this.reputation = Math.max(MIN_REP, Math.min(MAX_REP, this.reputation + delta));
    }

    public int shardCount() {
        return Integer.bitCount(this.collectedShardsMask & 0xFFFF);
    }

    public boolean hasShard(int index) {
        if (index < 0 || index >= TOTAL_SHARDS) return false;
        return (this.collectedShardsMask & (1 << index)) != 0;
    }

    public boolean unlockShard(int index) {
        if (index < 0 || index >= TOTAL_SHARDS) return false;
        int bit = 1 << index;
        if ((this.collectedShardsMask & bit) != 0) return false;
        this.collectedShardsMask |= bit;
        return true;
    }

    public boolean hasTerminal(int bit) {
        return (this.unlockedTerminalsMask & bit) != 0;
    }

    public boolean unlockTerminal(int bit) {
        if ((this.unlockedTerminalsMask & bit) != 0) return false;
        this.unlockedTerminalsMask |= bit;
        return true;
    }

    public String rankName() {
        if (reputation <= -50) return "Public Menace";
        if (reputation <= -25) return "Wanted Rogue";
        if (reputation < 25) return "Unknown";
        if (reputation < 65) return "Local Vigilante";
        if (reputation < 120) return "City Protector";
        return "Earth's Mightiest";
    }

    public int rankColorArgb() {
        if (reputation <= -50) return 0xFFFF2B45;
        if (reputation <= -25) return 0xFFFF7A36;
        if (reputation < 25) return 0xFFAAB8C8;
        if (reputation < 65) return 0xFF4CC4FF;
        if (reputation < 120) return 0xFF32FF72;
        return 0xFFFFD84A;
    }
}
