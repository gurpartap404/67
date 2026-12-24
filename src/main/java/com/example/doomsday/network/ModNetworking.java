package com.example.doomsday.network;

import com.example.doomsday.power.PowerManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ModNetworking {
    public static void register() {
        PayloadTypeRegistry.playC2S().register(UseAbilityC2S.TYPE, UseAbilityC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectKitC2S.TYPE, SelectKitC2S.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPowerS2C.TYPE, SyncPowerS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncHeroSuitS2C.TYPE, SyncHeroSuitS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(SpawnVfxS2C.TYPE, SpawnVfxS2C.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(UseAbilityC2S.TYPE,
                (payload, context) -> PowerManager.use(context.player(), payload.slot()));
        ServerPlayNetworking.registerGlobalReceiver(SelectKitC2S.TYPE,
                (payload, context) -> PowerManager.select(context.player(), payload.kit().orElse(null)));
    }
}
