package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server action from the Story Menu (M):
 *   "start"    -> starts missionId
 *   "abandon"  -> abandons active mission
 *   "teleport" -> teleports to missionId's bound landmark location (if set)
 */
public record MissionActionC2S(String action, String missionId) implements CustomPacketPayload {
    public static final Type<MissionActionC2S> TYPE = new Type<>(DoomsdayHeroes.id("mission_action"));
    public static final StreamCodec<FriendlyByteBuf, MissionActionC2S> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, MissionActionC2S::action,
            ByteBufCodecs.STRING_UTF8, MissionActionC2S::missionId,
            MissionActionC2S::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
