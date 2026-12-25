package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Syncs an optional alternate 64x64 player skin filename (without .png, e.g. "spider_man_black_eyes")
 * for any player. Empty string clears the override back to the active hero's base skin.
 */
public record SyncSkinVariantS2C(int entityId, String variant) implements CustomPacketPayload {
    public static final Type<SyncSkinVariantS2C> TYPE = new Type<>(DoomsdayHeroes.id("sync_skin_variant"));

    public static final StreamCodec<FriendlyByteBuf, SyncSkinVariantS2C> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncSkinVariantS2C::entityId,
            ByteBufCodecs.STRING_UTF8, SyncSkinVariantS2C::variant,
            SyncSkinVariantS2C::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void broadcast(ServerPlayer target, String variant) {
        if (target.level().getServer() == null) return;
        SyncSkinVariantS2C pkt = new SyncSkinVariantS2C(target.getId(), variant == null ? "" : variant);
        for (ServerPlayer viewer : target.level().getServer().getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(viewer, TYPE)) {
                ServerPlayNetworking.send(viewer, pkt);
            }
        }
    }
}
