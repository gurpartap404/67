package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.power.AbilitySlot;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Lightweight C2S packet sent only when the player presses or releases a held beam key (e.g. R).
 */
public record BeamStateC2S(AbilitySlot slot, boolean active) implements CustomPacketPayload {
    public static final Type<BeamStateC2S> TYPE = new Type<>(DoomsdayHeroes.id("beam_state_c2s"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BeamStateC2S> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeByte(p.slot.ordinal());
                buf.writeBoolean(p.active);
            },
            buf -> {
                AbilitySlot[] values = AbilitySlot.values();
                int ord = buf.readByte() & 0xFF;
                AbilitySlot slot = ord < values.length ? values[ord] : AbilitySlot.PRIMARY;
                boolean active = buf.readBoolean();
                return new BeamStateC2S(slot, active);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
