package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server actions for the open-world Fast-Travel UI:
 *   "fast_travel" -> warps player to unlocked district targetId
 */
public record OpenWorldActionC2S(String action, String targetId) implements CustomPacketPayload {
    public static final Type<OpenWorldActionC2S> TYPE = new Type<>(DoomsdayHeroes.id("open_world_action"));
    public static final StreamCodec<FriendlyByteBuf, OpenWorldActionC2S> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, OpenWorldActionC2S::action,
            ByteBufCodecs.STRING_UTF8, OpenWorldActionC2S::targetId,
            OpenWorldActionC2S::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
