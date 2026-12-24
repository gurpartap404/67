package com.example.doomsday.client;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.entity.ModEntities;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.IronManKit;
import com.example.doomsday.network.SyncHeroSuitS2C;
import com.example.doomsday.network.SyncPowerS2C;
import com.example.doomsday.network.UseAbilityC2S;
import com.example.doomsday.power.AbilitySlot;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class DoomsdayHeroesClient implements ClientModInitializer {
    /** Latest state from the server, or null. */
    static SyncPowerS2C state;
    private static final Map<Integer, Identifier> REMOTE_SUITS = new HashMap<>();
    private static final Map<Identifier, Optional<ClientAsset.ResourceTexture>> SKIN_CACHE = new HashMap<>();
    private static ResourceManager lastResourceManager;
    private static int rapidFireTickCooldown = 0;

    static Identifier activeKit() {
        return state != null ? state.active().orElse(null) : null;
    }

    static Identifier remoteHeroSuit(int entityId) {
        return REMOTE_SUITS.get(entityId);
    }

    static boolean isDoomActive() {
        return state != null && state.active().map(DoomKit.ID::equals).orElse(false);
    }

    static boolean isRapidPrimaryActive() {
        if (state == null) return false;
        Identifier active = state.active().orElse(null);
        return DoomKit.ID.equals(active) || IronManKit.ID.equals(active);
    }

    /** Returns the active hero kit ID for any client player (local or remote). */
    public static Identifier resolveActiveKitFor(AbstractClientPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && player.getId() == mc.player.getId()) {
            Identifier local = activeKit();
            if (local != null) return local;
        }
        return REMOTE_SUITS.get(player.getId());
    }

    /**
     * Resolves a real 64x64 player skin at assets/doomsdayheroes/textures/entity/skins/<hero>.png.
     * Returns null safely if the PNG file has not been dropped in yet, so vanilla skin is kept.
     */
    public static ClientAsset.ResourceTexture resolveHeroSkinAsset(Identifier kitId) {
        Minecraft mc = Minecraft.getInstance();
        ResourceManager rm = mc.getResourceManager();
        if (rm != lastResourceManager) {
            SKIN_CACHE.clear();
            lastResourceManager = rm;
        }
        return SKIN_CACHE.computeIfAbsent(kitId, id -> {
            String hero = id.getPath();
            Identifier pngPath = DoomsdayHeroes.id("textures/entity/skins/" + hero + ".png");
            if (rm.getResource(pngPath).isPresent()) {
                // ResourceTexture(id) automatically maps to textures/<path>.png in 1.21.9+
                return Optional.of(new ClientAsset.ResourceTexture(DoomsdayHeroes.id("entity/skins/" + hero)));
            }
            return Optional.empty();
        }).orElse(null);
    }

    @Override
    public void onInitializeClient() {
        ModKeys.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            if (rapidFireTickCooldown > 0) rapidFireTickCooldown--;

            if (isRapidPrimaryActive() && client.screen == null) {
                // Zero-cooldown continuous fire while holding R (Doctor Doom & Iron Man)
                boolean tapped = false;
                while (ModKeys.PRIMARY.consumeClick()) {
                    tapped = true;
                }
                if ((ModKeys.PRIMARY.isDown() || tapped) && rapidFireTickCooldown <= 0) {
                    ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.PRIMARY));
                    rapidFireTickCooldown = 2;
                }
            } else {
                rapidFireTickCooldown = 0;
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
            SKIN_CACHE.clear();
            lastResourceManager = null;
            rapidFireTickCooldown = 0;
        });
        HudElementRegistry.addLast(DoomsdayHeroes.id("power_hud"), PowerHud::render);

        EntityRendererRegistry.register(ModEntities.THROWN_STORMBREAKER,
                ctx -> new ThrownItemRenderer<>(ctx, 1.35F, true));
    }
}
