package com.example.doomsday.client.mixin;

import com.example.doomsday.client.DoomsdayHeroesClient;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.HumanTorchKit;
import com.example.doomsday.kit.IronManKit;
import com.example.doomsday.kit.ThorKit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dynamic third-person limb poses during active flight for Iron Man, Human Torch,
 * Thor, and Doctor Doom. Leaves overlay child parts (hat/jacket/sleeves/pants) untouched
 * because in 1.21.9+/1.21.11 they are children of the base ModelParts.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelFlightMixin extends HumanoidModel<AvatarRenderState> {
    protected PlayerModelFlightMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void doomsdayheroes$applyHeroFlightPose(AvatarRenderState state, CallbackInfo ci) {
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
        float t = state.ageInTicks;
        float sway = Mth.sin(t * 0.14F) * 0.06F;

        if (IronManKit.ID.equals(kit)) {
            // Repulsor stabilizer pose: arms swept back and angled outward, legs locked straight
            float leanRad = Mth.lerp(factor, 12.0F, 72.0F) * Mth.DEG_TO_RAD;
            this.head.xRot -= leanRad * 0.65F;
            this.rightArm.xRot = Mth.lerp(factor, 0.18F, 0.42F) + sway * 0.4F;
            this.leftArm.xRot = Mth.lerp(factor, 0.18F, 0.42F) - sway * 0.4F;
            this.rightArm.zRot = Mth.lerp(factor, 0.34F, 0.24F);
            this.leftArm.zRot = -Mth.lerp(factor, 0.34F, 0.24F);
            this.rightLeg.xRot = 0.08F + sway;
            this.leftLeg.xRot = 0.08F - sway;
            this.rightLeg.zRot = 0.03F;
            this.leftLeg.zRot = -0.03F;
        } else if (HumanTorchKit.ID.equals(kit)) {
            // Superman/rocket flight: arms sweep forward slightly at hover or trail sharply at full burn
            float leanRad = Mth.lerp(factor, 12.0F, 72.0F) * Mth.DEG_TO_RAD;
            this.head.xRot -= leanRad * 0.65F;
            this.rightArm.xRot = Mth.lerp(factor, -0.25F, 0.35F) + sway;
            this.leftArm.xRot = Mth.lerp(factor, -0.25F, -1.65F * (1.0F - factor * 0.4F)) - sway;
            this.rightArm.zRot = Mth.lerp(factor, 0.26F, 0.2F);
            this.leftArm.zRot = -Mth.lerp(factor, 0.26F, 0.16F);
            this.rightLeg.xRot = 0.1F + sway * 1.1F;
            this.leftLeg.xRot = 0.04F - sway * 1.1F;
            this.rightLeg.zRot = 0.02F;
            this.leftLeg.zRot = -0.02F;
        } else if (ThorKit.ID.equals(kit)) {
            // God-of-Thunder: Stormbreaker right arm thrust forward/up, left arm trailing back
            float leanRad = Mth.lerp(factor, 16.0F, 50.0F) * Mth.DEG_TO_RAD;
            this.head.xRot -= leanRad * 0.55F;
            this.rightArm.xRot = Mth.lerp(factor, -1.75F, -2.35F) + sway * 0.3F;
            this.rightArm.zRot = 0.18F;
            this.leftArm.xRot = Mth.lerp(factor, 0.15F, 0.52F) - sway * 0.4F;
            this.leftArm.zRot = -0.28F;
            this.rightLeg.xRot = 0.18F + sway;
            this.leftLeg.xRot = 0.34F - sway;
            this.rightLeg.zRot = 0.04F;
            this.leftLeg.zRot = -0.04F;
        } else if (DoomKit.ID.equals(kit)) {
            // Regal hovering pose: upright, arms subtly spread/folded, gentle drift in legs
            float leanRad = Mth.lerp(factor, 4.0F, 18.0F) * Mth.DEG_TO_RAD;
            this.head.xRot -= leanRad * 0.45F;
            this.rightArm.xRot = -0.28F + sway * 0.25F;
            this.leftArm.xRot = -0.28F - sway * 0.25F;
            this.rightArm.zRot = 0.24F + Mth.sin(t * 0.08F) * 0.04F;
            this.leftArm.zRot = -0.24F - Mth.sin(t * 0.08F) * 0.04F;
            this.rightLeg.xRot = 0.12F + sway * 0.5F;
            this.leftLeg.xRot = 0.22F - sway * 0.5F;
            this.rightLeg.zRot = 0.02F;
            this.leftLeg.zRot = -0.02F;
        }
    }
}
