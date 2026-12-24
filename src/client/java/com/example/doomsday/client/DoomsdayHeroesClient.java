package com.example.doomsday.client;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.network.SyncPowerS2C;
import com.example.doomsday.network.UseAbilityC2S;
import com.example.doomsday.power.AbilitySlot;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

public class DoomsdayHeroesClient implements ClientModInitializer {
    /** Latest state from the server, or null. */
    static SyncPowerS2C state;

    @Override
    public void onInitializeClient() {
        ModKeys.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (ModKeys.PRIMARY.consumeClick()) ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.PRIMARY));
            while (ModKeys.SECONDARY.consumeClick()) ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.SECONDARY));
            while (ModKeys.TERTIARY.consumeClick()) ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.TERTIARY));
            while (ModKeys.MENU.consumeClick()) client.setScreen(new PowerMenuScreen());
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncPowerS2C.TYPE, (payload, context) -> state = payload);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> state = null);
        HudElementRegistry.addLast(DoomsdayHeroes.id("power_hud"), PowerHud::render);
    }
}
