package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Syncs open-world sandbox state to the client Fisk-style HUD compass, alert banner,
 * shard counter, reputation badge, and live unlocked Fast-Travel terminal markers.
 */
public record SyncOpenWorldS2C(
        int reputation,
        String rankName,
        int rankColorArgb,
        int unlockedTerminalsMask,
        int collectedShardsMask,
        int crimesStopped,
        boolean crimeActive,
        String crimeTitle,
        double crimeX,
        double crimeY,
        double crimeZ,
        int crimeAccentArgb,
        String alertBanner,
        int alertTicks,
        List<TerminalMarker> terminals
) implements CustomPacketPayload {
    public static final Type<SyncOpenWorldS2C> TYPE = new Type<>(DoomsdayHeroes.id("sync_open_world"));
    public static final StreamCodec<FriendlyByteBuf, SyncOpenWorldS2C> CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), SyncOpenWorldS2C::read);

    public record TerminalMarker(String id, int bit, String name, double x, double y, double z, int accentArgb) {}

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(reputation);
        buf.writeUtf(rankName);
        buf.writeInt(rankColorArgb);
        buf.writeVarInt(unlockedTerminalsMask);
        buf.writeVarInt(collectedShardsMask);
        buf.writeVarInt(crimesStopped);
        buf.writeBoolean(crimeActive);
        buf.writeUtf(crimeTitle);
        buf.writeDouble(crimeX);
        buf.writeDouble(crimeY);
        buf.writeDouble(crimeZ);
        buf.writeInt(crimeAccentArgb);
        buf.writeUtf(alertBanner);
        buf.writeVarInt(alertTicks);
        buf.writeVarInt(terminals.size());
        for (TerminalMarker t : terminals) {
            buf.writeUtf(t.id);
            buf.writeVarInt(t.bit);
            buf.writeUtf(t.name);
            buf.writeDouble(t.x);
            buf.writeDouble(t.y);
            buf.writeDouble(t.z);
            buf.writeInt(t.accentArgb);
        }
    }

    private static SyncOpenWorldS2C read(FriendlyByteBuf buf) {
        int rep = buf.readVarInt();
        String rank = buf.readUtf();
        int rankCol = buf.readInt();
        int termMask = buf.readVarInt();
        int shardMask = buf.readVarInt();
        int crimes = buf.readVarInt();
        boolean cActive = buf.readBoolean();
        String cTitle = buf.readUtf();
        double cx = buf.readDouble();
        double cy = buf.readDouble();
        double cz = buf.readDouble();
        int cCol = buf.readInt();
        String alert = buf.readUtf();
        int alertTicks = buf.readVarInt();
        int count = buf.readVarInt();
        List<TerminalMarker> list = new ArrayList<>(Math.max(0, Math.min(count, 16)));
        for (int i = 0; i < count; i++) {
            list.add(new TerminalMarker(
                    buf.readUtf(),
                    buf.readVarInt(),
                    buf.readUtf(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readInt()
            ));
        }
        return new SyncOpenWorldS2C(
                rep, rank, rankCol, termMask, shardMask, crimes,
                cActive, cTitle, cx, cy, cz, cCol, alert, alertTicks, list
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
