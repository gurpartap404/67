package com.example.doomsday.client.mixin;

import com.example.doomsday.client.vfx.ScreenShakeState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies decaying symmetric camera shake during big hero impacts (Thor Sky-Smash,
 * Doom Cataclysm, Thing Earthquake, Human Torch Supernova, Iron Man Unibeam).
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererShakeMixin {
    @Inject(method = "bobHurt", at = @At("TAIL"))
    private void doomsdayheroes$applyScreenShake(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (!ScreenShakeState.isActive(partialTick)) return;
        poseStack.mulPose(Axis.ZP.rotationDegrees(ScreenShakeState.rollDegrees(partialTick)));
        poseStack.mulPose(Axis.XP.rotationDegrees(ScreenShakeState.pitchDegrees(partialTick)));
        poseStack.mulPose(Axis.YP.rotationDegrees(ScreenShakeState.yawDegrees(partialTick)));
    }
}
