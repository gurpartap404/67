package com.example.doomsday.client.mixin;

import com.example.doomsday.client.HeroHandAnimState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies snappy first-person view power animations on the main hand (blaster beams,
 * throws, ground slams, and guard/barrier poses) driven by HeroHandAnimState.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererAnimMixin {
    @Unique
    private boolean doomsdayheroes$pushed = false;

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void doomsdayheroes$pushHeroHandAnim(
            AbstractClientPlayer player,
            float frameInterp,
            float xRot,
            InteractionHand hand,
            float attack,
            ItemStack itemStack,
            float inverseArmHeight,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int lightCoords,
            CallbackInfo ci) {
        this.doomsdayheroes$pushed = false;
        if (hand != InteractionHand.MAIN_HAND || !HeroHandAnimState.isActive()) return;

        poseStack.pushPose();
        this.doomsdayheroes$pushed = true;

        float p = HeroHandAnimState.progress(frameInterp);
        float elapsed = HeroHandAnimState.elapsed(frameInterp);
        float shake = HeroHandAnimState.shake(frameInterp);
        float sign = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        switch (HeroHandAnimState.type()) {
            case BEAM -> {
                // Raise arm forward straight toward the crosshair with high-frequency recoil jitter
                float raise = Mth.sin(Math.min(1.0F, p * 4.0F) * (float) (Math.PI * 0.5));
                float decay = p > 0.72F ? (1.0F - p) / 0.28F : 1.0F;
                float env = Mth.clamp(raise * decay, 0.0F, 1.0F);
                float jitterX = Mth.sin(elapsed * 4.2F) * 0.014F * shake;
                float jitterY = Mth.cos(elapsed * 5.7F) * 0.016F * shake;
                float kickZ = Mth.abs(Mth.sin(elapsed * 3.1F)) * 0.055F * shake;

                poseStack.translate(sign * -0.14F * env + jitterX, 0.14F * env + jitterY, -0.22F * env + kickZ);
                poseStack.mulPose(Axis.XP.rotationDegrees(44.0F * env));
                poseStack.mulPose(Axis.YP.rotationDegrees(sign * 14.0F * env));
            }
            case THROW -> {
                // Snappy wind-up tilt followed by fast forward flick/swing across the screen
                if (p < 0.30F) {
                    float w = p / 0.30F;
                    float e = Mth.sin(w * (float) (Math.PI * 0.5));
                    poseStack.translate(sign * 0.14F * e, 0.16F * e, 0.14F * e);
                    poseStack.mulPose(Axis.XP.rotationDegrees(26.0F * e));
                    poseStack.mulPose(Axis.YP.rotationDegrees(sign * -24.0F * e));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(sign * -20.0F * e));
                } else {
                    float f = (p - 0.30F) / 0.70F;
                    float swing = Mth.sin(f * (float) Math.PI);
                    poseStack.translate(sign * -0.32F * swing, -0.06F * swing, -0.34F * swing);
                    poseStack.mulPose(Axis.XP.rotationDegrees(-48.0F * swing));
                    poseStack.mulPose(Axis.YP.rotationDegrees(sign * 34.0F * swing));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(sign * 18.0F * swing));
                }
            }
            case SLAM -> {
                // Dramatic overhead arm raise followed by fast downward slam dip + recoil shake
                if (p < 0.40F) {
                    float up = Mth.sin((p / 0.40F) * (float) (Math.PI * 0.5));
                    poseStack.translate(sign * -0.06F * up, 0.32F * up, -0.04F * up);
                    poseStack.mulPose(Axis.XP.rotationDegrees(52.0F * up));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(sign * 10.0F * up));
                } else {
                    float down = (p - 0.40F) / 0.60F;
                    float impact = Mth.sin(down * (float) Math.PI);
                    float sh = Mth.sin(elapsed * 6.5F) * 0.03F * shake * impact;
                    poseStack.translate(sign * -0.10F * impact + sh, -0.28F * impact + Math.abs(sh) * 0.5F, -0.26F * impact);
                    poseStack.mulPose(Axis.XP.rotationDegrees(-62.0F * impact));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(sign * -14.0F * impact + sh * 80.0F));
                }
            }
            case GUARD -> {
                // Inward guard-raise pose while activating barrier/shield
                float env = Mth.sin(p * (float) Math.PI);
                poseStack.translate(sign * -0.26F * env, 0.14F * env, -0.12F * env);
                poseStack.mulPose(Axis.YP.rotationDegrees(sign * -40.0F * env));
                poseStack.mulPose(Axis.ZP.rotationDegrees(sign * 22.0F * env));
                poseStack.mulPose(Axis.XP.rotationDegrees(10.0F * env));
            }
            case NONE -> {}
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void doomsdayheroes$popHeroHandAnim(
            AbstractClientPlayer player,
            float frameInterp,
            float xRot,
            InteractionHand hand,
            float attack,
            ItemStack itemStack,
            float inverseArmHeight,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int lightCoords,
            CallbackInfo ci) {
        if (this.doomsdayheroes$pushed) {
            this.doomsdayheroes$pushed = false;
            poseStack.popPose();
        }
    }
}
