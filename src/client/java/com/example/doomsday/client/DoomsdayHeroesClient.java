package com.example.doomsday.client;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.network.SyncPowerS2C;
import com.example.doomsday.network.UseAbilityC2S;
import com.example.doomsday.power.AbilitySlot;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class DoomsdayHeroesClient implements ClientModInitializer {
    /** Latest state from the server, or null. */
    static SyncPowerS2C state;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(DoomsdayHeroes.id("powers"));
        KeyMapping primary = key("primary", GLFW.GLFW_KEY_R, category);
        KeyMapping secondary = key("secondary", GLFW.GLFW_KEY_G, category);
        KeyMapping menu = key("menu", GLFW.GLFW_KEY_K, category);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (primary.consumeClick()) ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.PRIMARY));
            while (secondary.consumeClick()) ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.SECONDARY));
            while (menu.consumeClick()) client.setScreen(new PowerMenuScreen());
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncPowerS2C.TYPE, (payload, context) -> state = payload);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> state = null);
        HudElementRegistry.addLast(DoomsdayHeroes.id("power_hud"), PowerHud::render);
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.doomsdayheroes." + name, InputConstants.Type.KEYSYM, code, category));
    }
}
