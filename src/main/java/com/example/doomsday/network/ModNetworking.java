package com.example.doomsday.network;

import com.example.doomsday.mission.MissionManager;
import com.example.doomsday.power.BeamManager;
import com.example.doomsday.power.PowerManager;
import com.example.doomsday.world.WorldEventManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ModNetworking {
    public static void register() {
        PayloadTypeRegistry.playC2S().register(UseAbilityC2S.TYPE, UseAbilityC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectKitC2S.TYPE, SelectKitC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(BeamStateC2S.TYPE, BeamStateC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(MissionActionC2S.TYPE, MissionActionC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(OpenWorldActionC2S.TYPE, OpenWorldActionC2S.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPowerS2C.TYPE, SyncPowerS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncHeroSuitS2C.TYPE, SyncHeroSuitS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(SpawnVfxS2C.TYPE, SpawnVfxS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(BeamStateS2C.TYPE, BeamStateS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncSkinVariantS2C.TYPE, SyncSkinVariantS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncMissionS2C.TYPE, SyncMissionS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncOpenWorldS2C.TYPE, SyncOpenWorldS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenFastTravelS2C.TYPE, OpenFastTravelS2C.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(UseAbilityC2S.TYPE,
                (payload, context) -> PowerManager.use(context.player(), payload.slot()));
        ServerPlayNetworking.registerGlobalReceiver(SelectKitC2S.TYPE,
                (payload, context) -> PowerManager.select(context.player(), payload.kit().orElse(null)));
        ServerPlayNetworking.registerGlobalReceiver(BeamStateC2S.TYPE,
                (payload, context) -> BeamManager.handleClientToggle(context.player(), payload.slot(), payload.active()));
        ServerPlayNetworking.registerGlobalReceiver(MissionActionC2S.TYPE,
                (payload, context) -> MissionManager.handleAction(context.player(), payload.action(), payload.missionId()));
        ServerPlayNetworking.registerGlobalReceiver(OpenWorldActionC2S.TYPE,
                (payload, context) -> WorldEventManager.handleAction(context.player(), payload.action(), payload.targetId()));
    }
}
