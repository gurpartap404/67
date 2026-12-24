package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.power.AbilitySlot;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * State-driven S2C packet sent ONLY when a continuous beam starts or stops.
 * Clients render the beam persistently every frame using interpolated entity pose.
 */
public record BeamStateS2C(
        int entityId,
        AbilitySlot slot,
        boolean active,
        int colorHex,
        float range
) implements CustomPacketPayload {
    public static final Type<BeamStateS2C> TYPE = new Type<>(DoomsdayHeroes.id("beam_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BeamStateS2C> CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), BeamStateS2C::read);

    public static final double BROADCAST_RANGE = 96.0;

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeByte(slot.ordinal());
        buf.writeBoolean(active);
        buf.writeInt(colorHex);
        buf.writeFloat(range);
    }

    private static BeamStateS2C read(RegistryFriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int ordinal = buf.readByte() & 0xFF;
        AbilitySlot[] values = AbilitySlot.values();
        AbilitySlot slot = ordinal < values.length ? values[ordinal] : AbilitySlot.PRIMARY;
        boolean active = buf.readBoolean();
        int colorHex = buf.readInt();
        float range = buf.readFloat();
        return new BeamStateS2C(entityId, slot, active, colorHex, range);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void broadcast(ServerLevel level, ServerPlayer source, AbilitySlot slot,
                                 boolean active, int colorHex, float range) {
        BeamStateS2C packet = new BeamStateS2C(source.getId(), slot, active, colorHex, range);
        double maxDistSqr = BROADCAST_RANGE * BROADCAST_RANGE;
        for (ServerPlayer viewer : level.players()) {
            if (viewer == source || viewer.position().distanceToSqr(source.position()) <= maxDistSqr) {
                if (ServerPlayNetworking.canSend(viewer, TYPE)) {
                    ServerPlayNetworking.send(viewer, packet);
                }
            }
        }
    }
}
