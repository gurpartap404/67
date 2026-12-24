package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.power.AbilitySlot;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record UseAbilityC2S(AbilitySlot slot) implements CustomPacketPayload {
    public static final Type<UseAbilityC2S> TYPE = new Type<>(DoomsdayHeroes.id("use_ability"));
    public static final StreamCodec<RegistryFriendlyByteBuf, UseAbilityC2S> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.slot.ordinal()),
            buf -> {
                AbilitySlot[] values = AbilitySlot.values();
                int ordinal = buf.readVarInt();
                if (ordinal < 0 || ordinal >= values.length) ordinal = 0;
                return new UseAbilityC2S(values[ordinal]);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
