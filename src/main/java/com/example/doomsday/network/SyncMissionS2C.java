package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Syncs the player's active Story Mode mission tracker state (plus completed bitmask)
 * to the client Fisk-style HUD tracker and Story Menu (M).
 */
public record SyncMissionS2C(
        boolean active,
        String missionId,
        String title,
        String objective,
        double targetX,
        double targetY,
        double targetZ,
        int progress,
        int goal,
        int wave,
        int maxWaves,
        int phase,
        int accentArgb,
        int completedMask
) implements CustomPacketPayload {
    public static final Type<SyncMissionS2C> TYPE = new Type<>(DoomsdayHeroes.id("sync_mission"));
    public static final StreamCodec<FriendlyByteBuf, SyncMissionS2C> CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), SyncMissionS2C::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(active);
        buf.writeUtf(missionId);
        buf.writeUtf(title);
        buf.writeUtf(objective);
        buf.writeDouble(targetX);
        buf.writeDouble(targetY);
        buf.writeDouble(targetZ);
        buf.writeVarInt(progress);
        buf.writeVarInt(goal);
        buf.writeVarInt(wave);
        buf.writeVarInt(maxWaves);
        buf.writeVarInt(phase);
        buf.writeInt(accentArgb);
        buf.writeVarInt(completedMask);
    }

    private static SyncMissionS2C read(FriendlyByteBuf buf) {
        return new SyncMissionS2C(
                buf.readBoolean(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readInt(),
                buf.readVarInt()
        );
    }

    public static SyncMissionS2C inactive(int completedMask) {
        return new SyncMissionS2C(false, "", "", "", 0, 0, 0, 0, 1, 0, 0, 0, 0xFF4CC4FF, completedMask);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
