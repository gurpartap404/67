package com.example.doomsday.client.render;

import com.example.doomsday.entity.InfinityShardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Renders floating Infinity Shards / Stark Data Cores with smooth vertical bobbing and dual-axis crystal spin.
 */
public class InfinityShardRenderer
        extends EntityRenderer<InfinityShardEntity, InfinityShardRenderState> {
    private final ItemModelResolver itemModelResolver;

    public InfinityShardRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.2F;
    }

    @Override
    public InfinityShardRenderState createRenderState() {
        return new InfinityShardRenderState();
    }

    @Override
    public void extractRenderState(InfinityShardEntity entity, InfinityShardRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        this.itemModelResolver.updateForNonLiving(state.item, entity.getItem(), ItemDisplayContext.FIXED, entity);
        float t = entity.tickCount + partialTick;
        state.spinDeg = t * 5.2F;
        state.bobY = 0.45F + Mth.sin(t * 0.14F) * 0.16F;
    }

    @Override
    public void submit(InfinityShardRenderState state, PoseStack poseStack,
                       SubmitNodeCollector collector, CameraRenderState cameraState) {
        poseStack.pushPose();
        poseStack.translate(0.0F, state.bobY, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.spinDeg));
        poseStack.mulPose(Axis.ZP.rotationDegrees(18.0F * Mth.sin(state.spinDeg * 0.03F)));
        poseStack.scale(0.95F, 0.95F, 0.95F);
        state.item.submit(poseStack, collector, 0x00F000F0, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        super.submit(state, poseStack, collector, cameraState);
    }
}
