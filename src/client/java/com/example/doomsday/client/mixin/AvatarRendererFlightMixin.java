package com.example.doomsday.client.mixin;

import com.example.doomsday.client.DoomsdayHeroesClient;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.HumanTorchKit;
import com.example.doomsday.kit.IronManKit;
import com.example.doomsday.kit.ThorKit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies dynamic forward body pitch during active creative-style flight for
 * Iron Man, Human Torch, Thor, and Doctor Doom. Ground animations remain untouched.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererFlightMixin {
    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void doomsdayheroes$applyHeroFlightLean(AvatarRenderState state, PoseStack poseStack,
                                                    float bodyRot, float entityScale, CallbackInfo ci) {
        if (state.isFallFlying || state.isVisuallySwimming || state.isPassenger) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(state.id);
        if (!(entity instanceof AbstractClientPlayer player) || !player.getAbilities().flying) return;

        Identifier kit = DoomsdayHeroesClient.resolveActiveKitFor(player);
        if (kit == null) return;

        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        float horizSpeed = (float) Math.hypot(dx, dz);
        float factor = Mth.clamp(horizSpeed / 0.42F, 0.0F, 1.0F);

        float leanDeg;
        if (IronManKit.ID.equals(kit) || HumanTorchKit.ID.equals(kit)) {
            // Jet/Superman flight: slight hover lean up to dramatic horizontal dive
            leanDeg = Mth.lerp(factor, 12.0F, 72.0F);
        } else if (ThorKit.ID.equals(kit)) {
            // God-of-Thunder angled charge flight
            leanDeg = Mth.lerp(factor, 16.0F, 50.0F);
        } else if (DoomKit.ID.equals(kit)) {
            // Regal upright hovering boss pose with subtle forward tilt
            leanDeg = Mth.lerp(factor, 4.0F, 18.0F);
        } else {
            return;
        }

        // Lift slightly during steep horizontal pitch so legs/torso don't clip the shadow
        if (leanDeg > 20.0F) {
            poseStack.translate(0.0F, Mth.lerp(factor, 0.0F, 0.35F), 0.0F);
        }
        poseStack.mulPose(Axis.XP.rotationDegrees(-leanDeg));
    }
}
