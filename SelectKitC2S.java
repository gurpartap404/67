package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public record SelectKitC2S(Optional<Identifier> kit) implements CustomPacketPayload {
    public static final Type<SelectKitC2S> TYPE = new Type<>(DoomsdayHeroes.id("select_kit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectKitC2S> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.kit.isPresent());
                p.kit.ifPresent(id -> Identifier.STREAM_CODEC.encode(buf, id));
            },
            buf -> new SelectKitC2S(buf.readBoolean()
                    ? Optional.of(Identifier.STREAM_CODEC.decode(buf)) : Optional.empty()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
