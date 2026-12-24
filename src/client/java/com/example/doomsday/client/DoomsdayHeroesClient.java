package com.example.doomsday.client;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.entity.ModEntities;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.network.SyncHeroSuitS2C;
import com.example.doomsday.network.SyncPowerS2C;
import com.example.doomsday.network.UseAbilityC2S;
import com.example.doomsday.power.AbilitySlot;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public class DoomsdayHeroesClient implements ClientModInitializer {
    /** Latest state from the server, or null. */
    static SyncPowerS2C state;
    private static final Map<Integer, Identifier> REMOTE_SUITS = new HashMap<>();
    private static int doomBeamTickCooldown = 0;

    static Identifier activeKit() {
        return state != null ? state.active().orElse(null) : null;
    }

    static Identifier remoteHeroSuit(int entityId) {
        return REMOTE_SUITS.get(entityId);
    }

    static boolean isDoomActive() {
        return state != null && state.active().map(DoomKit.ID::equals).orElse(false);
    }

    @Override
    public void onInitializeClient() {
        ModKeys.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            if (doomBeamTickCooldown > 0) doomBeamTickCooldown--;

            if (isDoomActive() && client.screen == null) {
                // Continuous zero-cooldown beam while holding R (also handles quick single taps)
                boolean tapped = false;
                while (ModKeys.PRIMARY.consumeClick()) {
                    tapped = true;
                }
                if ((ModKeys.PRIMARY.isDown() || tapped) && doomBeamTickCooldown <= 0) {
                    ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.PRIMARY));
                    doomBeamTickCooldown = 2;
                }
            } else {
                doomBeamTickCooldown = 0;
                while (ModKeys.PRIMARY.consumeClick()) ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.PRIMARY));
            }

            while (ModKeys.SECONDARY.consumeClick()) ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.SECONDARY));
            while (ModKeys.TERTIARY.consumeClick()) ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.TERTIARY));
            while (ModKeys.QUATERNARY.consumeClick()) ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.QUATERNARY));
            while (ModKeys.MENU.consumeClick()) client.setScreen(new PowerMenuScreen());
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncPowerS2C.TYPE, (payload, context) -> state = payload);
        ClientPlayNetworking.registerGlobalReceiver(SyncHeroSuitS2C.TYPE, (payload, context) -> {
            if (payload.kit().isPresent()) {
                REMOTE_SUITS.put(payload.entityId(), payload.kit().get());
            } else {
                REMOTE_SUITS.remove(payload.entityId());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            state = null;
            REMOTE_SUITS.clear();
            doomBeamTickCooldown = 0;
        });
        HudElementRegistry.addLast(DoomsdayHeroes.id("power_hud"), PowerHud::render);

        EntityRendererRegistry.register(ModEntities.THROWN_STORMBREAKER,
                ctx -> new ThrownItemRenderer<>(ctx, 1.35F, true));

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityRenderer instanceof AvatarRenderer<?> avatarRenderer) {
                registrationHelper.register(new HeroArmorLayer(avatarRenderer));
            }
        });
    }
}
