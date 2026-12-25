package com.example.doomsday.client;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.client.render.CyberDroneRenderer;
import com.example.doomsday.client.render.DoombotRenderer;
import com.example.doomsday.client.render.InfinityShardRenderer;
import com.example.doomsday.client.render.ThrownVibraniumShieldRenderer;
import com.example.doomsday.client.vfx.ContinuousBeamRenderer;
import com.example.doomsday.client.vfx.ScreenShakeState;
import com.example.doomsday.client.vfx.VfxManager;
import com.example.doomsday.entity.ModEntities;
import com.example.doomsday.item.ModItems;
import com.example.doomsday.kit.CaptainAmericaKit;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.HumanTorchKit;
import com.example.doomsday.kit.InvisibleWomanKit;
import com.example.doomsday.kit.IronManKit;
import com.example.doomsday.kit.ScarletWitchKit;
import com.example.doomsday.kit.SpiderManKit;
import com.example.doomsday.kit.ThingKit;
import com.example.doomsday.kit.ThorKit;
import com.example.doomsday.network.BeamStateC2S;
import com.example.doomsday.network.BeamStateS2C;
import com.example.doomsday.network.OpenFastTravelS2C;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.SyncHeroSuitS2C;
import com.example.doomsday.network.SyncMissionS2C;
import com.example.doomsday.network.SyncOpenWorldS2C;
import com.example.doomsday.network.SyncPowerS2C;
import com.example.doomsday.network.SyncSkinVariantS2C;
import com.example.doomsday.network.UseAbilityC2S;
import com.example.doomsday.power.AbilitySlot;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EvokerRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.WitchRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class DoomsdayHeroesClient implements ClientModInitializer {
    /** Latest state from the server, or null. */
    static SyncPowerS2C state;
    /** Latest Story Mode mission tracker state from server, or null. */
    static SyncMissionS2C missionState;
    /** Latest open-world sandbox state (reputation, shards, crimes, terminals) from server, or null. */
    static SyncOpenWorldS2C openWorldState;
    private static final Map<Integer, Identifier> REMOTE_SUITS = new HashMap<>();
    private static final Map<Integer, String> SKIN_VARIANTS = new HashMap<>();
    private static final Map<Identifier, Optional<ClientAsset.ResourceTexture>> SKIN_CACHE = new HashMap<>();
    private static ResourceManager lastResourceManager;
    private static boolean primaryBeamHeld = false;
    private static int handAnimRefreshTicks = 0;

    static Identifier activeKit() {
        return state != null ? state.active().orElse(null) : null;
    }

    static boolean isPrimaryBeamHeld() {
        return primaryBeamHeld;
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
        return DoomKit.ID.equals(active) || IronManKit.ID.equals(active) || ScarletWitchKit.ID.equals(active);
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
     * Resolves an active alternate skin variant (e.g. spider_man_black_eyes.png) if set
     * by SyncSkinVariantS2C and present in assets/doomsdayheroes/textures/entity/skins/.
     */
    public static ClientAsset.ResourceTexture resolveSkinVariantAsset(AbstractClientPlayer player) {
        String variant = SKIN_VARIANTS.get(player.getId());
        if (variant == null || variant.isEmpty()) return null;
        return resolveSkinByName(variant);
    }

    /**
     * Resolves a real 64x64 player skin at assets/doomsdayheroes/textures/entity/skins/<hero>.png.
     * Returns null safely if the PNG file has not been dropped in yet, so vanilla skin is kept.
     */
    public static ClientAsset.ResourceTexture resolveHeroSkinAsset(Identifier kitId) {
        return resolveSkinByName(kitId.getPath());
    }

    private static ClientAsset.ResourceTexture resolveSkinByName(String name) {
        Minecraft mc = Minecraft.getInstance();
        ResourceManager rm = mc.getResourceManager();
        if (rm != lastResourceManager) {
            SKIN_CACHE.clear();
            lastResourceManager = rm;
        }
        Identifier key = DoomsdayHeroes.id("skin/" + name);
        return SKIN_CACHE.computeIfAbsent(key, k -> {
            Identifier pngPath = DoomsdayHeroes.id("textures/entity/skins/" + name + ".png");
            if (rm.getResource(pngPath).isPresent()) {
                // ResourceTexture(id) automatically maps to textures/<path>.png in 1.21.9+
                return Optional.of(new ClientAsset.ResourceTexture(DoomsdayHeroes.id("entity/skins/" + name)));
            }
            return Optional.empty();
        }).orElse(null);
    }

    private static void triggerAbilityAnim(Minecraft client, AbilitySlot slot) {
        Identifier kit = activeKit();
        if (kit == null || client.player == null) return;

        switch (slot) {
            case PRIMARY -> {
                if (DoomKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.BEAM, 6, 0.75F);
                    spawnMuzzleFlash(client, true);
                } else if (ScarletWitchKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.BEAM, 6, 0.85F);
                    spawnCrimsonMuzzleFlash(client);
                } else if (IronManKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.BEAM, 6, 0.8F);
                    spawnMuzzleFlash(client, false);
                } else if (SpiderManKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.THROW, 9, 0.35F);
                } else if (ThingKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.SLAM, 14, 0.85F);
                } else if (ThorKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.SLAM, 12, 0.7F);
                }
            }
            case SECONDARY -> {
                if (CaptainAmericaKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.THROW, 11, 0.45F);
                } else if (ThorKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.SLAM, 18, 1.0F);
                } else if (DoomKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.GUARD, 12, 0.2F);
                } else if (ScarletWitchKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.SLAM, 16, 0.75F);
                } else if (SpiderManKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.THROW, 10, 0.35F);
                }
            }
            case TERTIARY -> {
                if (InvisibleWomanKit.ID.equals(kit) || ScarletWitchKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.GUARD, 14, 0.25F);
                } else if (CaptainAmericaKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.SLAM, 16, 0.8F);
                }
            }
            case QUATERNARY -> {
                if (IronManKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.BEAM, 14, 1.1F);
                    spawnMuzzleFlash(client, false);
                } else if (ThingKit.ID.equals(kit) || HumanTorchKit.ID.equals(kit) || ScarletWitchKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.SLAM, 18, 1.15F);
                } else if (ThorKit.ID.equals(kit) || DoomKit.ID.equals(kit)) {
                    HeroHandAnimState.trigger(HeroHandAnimState.AnimType.BEAM, 14, 1.0F);
                    spawnMuzzleFlash(client, DoomKit.ID.equals(kit));
                }
            }
        }
    }

    private static void spawnCrimsonMuzzleFlash(Minecraft client) {
        if (client.level == null || client.player == null) return;
        Vec3 look = client.player.getLookAngle().normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() > 1.0E-4) right = right.normalize();
        Vec3 p = client.player.getEyePosition().add(look.scale(0.95)).add(right.scale(0.28)).subtract(0, 0.18, 0);
        client.level.addParticle(ParticleTypes.CRIMSON_SPORE, p.x, p.y, p.z, look.x * 0.08, look.y * 0.08, look.z * 0.08);
        client.level.addParticle(ParticleTypes.WITCH, p.x, p.y, p.z, look.x * 0.1, look.y * 0.1, look.z * 0.1);
    }

    private static void spawnMuzzleFlash(Minecraft client, boolean eldritchGreen) {
        if (client.level == null || client.player == null) return;
        Vec3 look = client.player.getLookAngle().normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() > 1.0E-4) right = right.normalize();
        Vec3 p = client.player.getEyePosition().add(look.scale(0.95)).add(right.scale(0.28)).subtract(0, 0.18, 0);
        if (eldritchGreen) {
            client.level.addParticle(ParticleTypes.HAPPY_VILLAGER, p.x, p.y, p.z, look.x * 0.08, look.y * 0.08, look.z * 0.08);
            client.level.addParticle(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, look.x * 0.12, look.y * 0.12, look.z * 0.12);
        } else {
            client.level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, look.x * 0.1, look.y * 0.1, look.z * 0.1);
            client.level.addParticle(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, look.x * 0.14, look.y * 0.14, look.z * 0.14);
        }
    }

    @Override
    public void onInitializeClient() {
        ModKeys.register();

        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() && player == Minecraft.getInstance().player) {
                ItemStack stack = player.getItemInHand(hand);
                if (stack.is(ModItems.VIBRANIUM_SHIELD)
                        || (stack.is(ModItems.STORMBREAKER_SHARD) && player.isShiftKeyDown())) {
                    if (!player.getCooldowns().isOnCooldown(stack)) {
                        HeroHandAnimState.trigger(HeroHandAnimState.AnimType.THROW, 11, 0.45F);
                    }
                }
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            VfxManager.tick();
            ScreenShakeState.tick();
            PowerHud.tick();
            if (client.player == null) {
                if (primaryBeamHeld) primaryBeamHeld = false;
                return;
            }
            HeroHandAnimState.tick();
            if (handAnimRefreshTicks > 0) handAnimRefreshTicks--;

            if (isRapidPrimaryActive() && client.screen == null) {
                // Drain queued taps and drive persistent state-driven beams (send ONLY on start/stop)
                while (ModKeys.PRIMARY.consumeClick()) {}
                boolean shouldHold = ModKeys.PRIMARY.isDown();
                if (shouldHold != primaryBeamHeld) {
                    primaryBeamHeld = shouldHold;
                    ClientPlayNetworking.send(new BeamStateC2S(AbilitySlot.PRIMARY, shouldHold));
                }
                if (primaryBeamHeld && handAnimRefreshTicks <= 0) {
                    triggerAbilityAnim(client, AbilitySlot.PRIMARY);
                    handAnimRefreshTicks = 4;
                }
            } else {
                if (primaryBeamHeld) {
                    primaryBeamHeld = false;
                    ClientPlayNetworking.send(new BeamStateC2S(AbilitySlot.PRIMARY, false));
                }
                handAnimRefreshTicks = 0;
                while (ModKeys.PRIMARY.consumeClick()) {
                    ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.PRIMARY));
                    triggerAbilityAnim(client, AbilitySlot.PRIMARY);
                }
            }

            while (ModKeys.SECONDARY.consumeClick()) {
                ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.SECONDARY));
                triggerAbilityAnim(client, AbilitySlot.SECONDARY);
            }
            while (ModKeys.TERTIARY.consumeClick()) {
                ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.TERTIARY));
                triggerAbilityAnim(client, AbilitySlot.TERTIARY);
            }
            while (ModKeys.QUATERNARY.consumeClick()) {
                ClientPlayNetworking.send(new UseAbilityC2S(AbilitySlot.QUATERNARY));
                triggerAbilityAnim(client, AbilitySlot.QUATERNARY);
            }
            while (ModKeys.MENU.consumeClick()) client.setScreen(new PowerMenuScreen());
            while (ModKeys.STORY_MENU.consumeClick()) client.setScreen(new StoryMenuScreen());
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncPowerS2C.TYPE, (payload, context) -> {
            Identifier prev = state != null ? state.active().orElse(null) : null;
            Identifier next = payload.active().orElse(null);
            state = payload;
            if ((prev == null ? next != null : !prev.equals(next))) {
                PowerHud.onKitChanged(next);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(SyncHeroSuitS2C.TYPE, (payload, context) -> {
            if (payload.kit().isPresent()) {
                REMOTE_SUITS.put(payload.entityId(), payload.kit().get());
            } else {
                REMOTE_SUITS.remove(payload.entityId());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(SpawnVfxS2C.TYPE, (payload, context) -> VfxManager.spawn(payload));
        ClientPlayNetworking.registerGlobalReceiver(BeamStateS2C.TYPE, (payload, context) -> ContinuousBeamRenderer.handlePacket(payload));
        ClientPlayNetworking.registerGlobalReceiver(SyncSkinVariantS2C.TYPE, (payload, context) -> {
            if (payload.variant().isEmpty()) {
                SKIN_VARIANTS.remove(payload.entityId());
            } else {
                SKIN_VARIANTS.put(payload.entityId(), payload.variant());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(SyncMissionS2C.TYPE, (payload, context) -> missionState = payload);
        ClientPlayNetworking.registerGlobalReceiver(SyncOpenWorldS2C.TYPE, (payload, context) -> openWorldState = payload);
        ClientPlayNetworking.registerGlobalReceiver(OpenFastTravelS2C.TYPE, (payload, context) ->
                context.client().execute(() -> context.client().setScreen(new FastTravelScreen(payload))));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            state = null;
            missionState = null;
            openWorldState = null;
            REMOTE_SUITS.clear();
            SKIN_VARIANTS.clear();
            SKIN_CACHE.clear();
            lastResourceManager = null;
            primaryBeamHeld = false;
            handAnimRefreshTicks = 0;
            HeroHandAnimState.reset();
            VfxManager.clear();
            ScreenShakeState.reset();
            PowerHud.reset();
        });
        HudElementRegistry.addLast(DoomsdayHeroes.id("power_hud"), PowerHud::render);

        EntityRendererRegistry.register(ModEntities.THROWN_STORMBREAKER,
                ctx -> new ThrownItemRenderer<>(ctx, 1.35F, true));
        EntityRendererRegistry.register(ModEntities.THROWN_VIBRANIUM_SHIELD,
                ThrownVibraniumShieldRenderer::new);
        EntityRendererRegistry.register(ModEntities.SCARLET_WITCH_BOSS,
                WitchRenderer::new);
        EntityRendererRegistry.register(ModEntities.CITY_CIVILIAN,
                VillagerRenderer::new);
        EntityRendererRegistry.register(ModEntities.DOOMBOT,
                DoombotRenderer::new);
        EntityRendererRegistry.register(ModEntities.DRONE_STRIKER,
                CyberDroneRenderer::new);
        EntityRendererRegistry.register(ModEntities.DOCTOR_DOOM_BOSS,
                EvokerRenderer::new);
        EntityRendererRegistry.register(ModEntities.TRANSIT_TERMINAL,
                VillagerRenderer::new);
        EntityRendererRegistry.register(ModEntities.INFINITY_SHARD,
                InfinityShardRenderer::new);
    }
}
