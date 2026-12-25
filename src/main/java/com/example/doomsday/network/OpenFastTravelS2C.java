package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Opens the Fisk-style Fast-Travel screen on the client with the live district terminal list,
 * unlock bitmask, and exact world coordinates for each beacon.
 */
public record OpenFastTravelS2C(
        int unlockedMask,
        String currentTerminalId,
        List<TerminalEntry> terminals
) implements CustomPacketPayload {
    public static final Type<OpenFastTravelS2C> TYPE = new Type<>(DoomsdayHeroes.id("open_fast_travel"));
    public static final StreamCodec<FriendlyByteBuf, OpenFastTravelS2C> CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), OpenFastTravelS2C::read);

    public record TerminalEntry(String id, int bit, String name, String subtitle,
                                double x, double y, double z, int accentArgb) {}

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(unlockedMask);
        buf.writeUtf(currentTerminalId);
        buf.writeVarInt(terminals.size());
        for (TerminalEntry t : terminals) {
            buf.writeUtf(t.id);
            buf.writeVarInt(t.bit);
            buf.writeUtf(t.name);
            buf.writeUtf(t.subtitle);
            buf.writeDouble(t.x);
            buf.writeDouble(t.y);
            buf.writeDouble(t.z);
            buf.writeInt(t.accentArgb);
        }
    }

    private static OpenFastTravelS2C read(FriendlyByteBuf buf) {
        int mask = buf.readVarInt();
        String current = buf.readUtf();
        int n = buf.readVarInt();
        List<TerminalEntry> list = new ArrayList<>(Math.max(0, Math.min(n, 16)));
        for (int i = 0; i < n; i++) {
            list.add(new TerminalEntry(
                    buf.readUtf(),
                    buf.readVarInt(),
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readInt()
            ));
        }
        return new OpenFastTravelS2C(mask, current, list);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
