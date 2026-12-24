package com.example.doomsday.client.render;

import com.example.doomsday.client.vfx.VfxManager;
import com.example.doomsday.entity.ThrownVibraniumShield;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Renders the thrown Vibranium Shield laid flat and spinning horizontally in mid-air.
 */
public class ThrownVibraniumShieldRenderer
        extends EntityRenderer<ThrownVibraniumShield, ThrownVibraniumShieldRenderState> {
    private final ItemModelResolver itemModelResolver;

    public ThrownVibraniumShieldRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.25F;
    }

    @Override
    public ThrownVibraniumShieldRenderState createRenderState() {
        return new ThrownVibraniumShieldRenderState();
    }

    @Override
    public void extractRenderState(ThrownVibraniumShield entity, ThrownVibraniumShieldRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        this.itemModelResolver.updateForNonLiving(state.item, entity.getItem(), ItemDisplayContext.FIXED, entity);
        state.spinDeg = (entity.tickCount + partialTick) * 48.0F;
        VfxManager.recordShieldPos(entity.getId(), entity.getPosition(partialTick));
    }

    @Override
    public void submit(ThrownVibraniumShieldRenderState state, PoseStack poseStack,
                       SubmitNodeCollector collector, CameraRenderState cameraState) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(state.spinDeg));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.scale(1.35F, 1.35F, 1.35F);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        super.submit(state, poseStack, collector, cameraState);
    }
}
