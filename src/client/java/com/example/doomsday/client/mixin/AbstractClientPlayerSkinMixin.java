package com.example.doomsday.client.mixin;

import com.example.doomsday.client.DoomsdayHeroesClient;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces the player's actual 64x64 skin (base layer + hat/jacket/sleeve/pants overlays)
 * in first-person hands, third-person (F5), and multiplayer whenever a hero kit is active
 * and the matching PNG exists under assets/doomsdayheroes/textures/entity/skins/<hero>.png.
 * Safely falls back to the player's normal skin when the PNG is missing.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerSkinMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void doomsdayheroes$replaceHeroSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        ClientAsset.ResourceTexture custom = DoomsdayHeroesClient.resolveSkinVariantAsset(self);
        if (custom == null) {
            Identifier kit = DoomsdayHeroesClient.resolveActiveKitFor(self);
            if (kit == null) return;
            custom = DoomsdayHeroesClient.resolveHeroSkinAsset(kit);
            if (custom == null) return;
        }

        PlayerSkin original = cir.getReturnValue();
        cir.setReturnValue(new PlayerSkin(
                custom,
                original.cape(),
                original.elytra(),
                PlayerModelType.WIDE,
                true));
    }
}
