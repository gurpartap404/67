package com.example.doomsday.client.render;

import com.example.doomsday.entity.DoombotEntity;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Custom Latverian Doombot renderer: articulated silver-armor torso, green tunic/legs,
 * glowing emerald visor eyes, and heavy shoulder pauldrons — replaces generic ZombieRenderer!
 */
public class DoombotRenderer extends EntityRenderer<DoombotEntity, DoombotRenderState> {
    private static final ItemStack ARMOR_SILVER = new ItemStack(Items.IRON_BLOCK);
    private static final ItemStack ARMOR_CAPTAIN = new ItemStack(Items.NETHERITE_BLOCK);
    private static final ItemStack CLOAK_GREEN = new ItemStack(Items.GREEN_CONCRETE);
    private static final ItemStack CLOAK_CHAOS = new ItemStack(Items.RED_CONCRETE);
    private static final ItemStack VISOR_EMERALD = new ItemStack(Items.EMERALD_BLOCK);
    private static final ItemStack VISOR_CHAOS = new ItemStack(Items.REDSTONE_BLOCK);

    private final ItemModelResolver itemModelResolver;

    public DoombotRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.5F;
    }

    @Override
    public DoombotRenderState createRenderState() {
        return new DoombotRenderState();
    }

    @Override
    public void extractRenderState(DoombotEntity entity, DoombotRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        String name = entity.getCustomName() != null ? entity.getCustomName().getString() : "";
        boolean isCaptain = name.contains("Captain");
        boolean isChaos = name.contains("Chaos");

        this.itemModelResolver.updateForNonLiving(state.armor,
                isCaptain ? ARMOR_CAPTAIN : ARMOR_SILVER, ItemDisplayContext.FIXED, entity);
        this.itemModelResolver.updateForNonLiving(state.cloak,
                isChaos ? CLOAK_CHAOS : CLOAK_GREEN, ItemDisplayContext.FIXED, entity);
        this.itemModelResolver.updateForNonLiving(state.visor,
                isChaos ? VISOR_CHAOS : VISOR_EMERALD, ItemDisplayContext.FIXED, entity);

        double speed = entity.getDeltaMovement().horizontalDistance();
        float amp = (float) Mth.clamp(speed * 240.0, 0.0, 32.0);
        state.swingDeg = Mth.sin((entity.tickCount + partialTick) * 0.42F) * amp;
        state.bodyYaw = -entity.getYRot();
        state.scale = isCaptain ? 1.22F : 1.0F;
        state.isCaptain = isCaptain;
    }

    @Override
    public void submit(DoombotRenderState state, PoseStack poseStack,
                       SubmitNodeCollector collector, CameraRenderState cameraState) {
        poseStack.pushPose();
        poseStack.scale(state.scale, state.scale, state.scale);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.bodyYaw));

        // Left & right armored legs
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.translate(side * 0.16F, 0.62F, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(side * state.swingDeg));
            poseStack.translate(0.0F, -0.32F, 0.0F);
            poseStack.scale(0.24F, 0.64F, 0.24F);
            state.armor.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }

        // Torso (silver armor core + green Latverian tabard)
        poseStack.pushPose();
        poseStack.translate(0.0F, 1.02F, 0.0F);
        poseStack.scale(0.56F, 0.72F, 0.34F);
        state.armor.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0F, 1.00F, 0.02F);
        poseStack.scale(0.42F, 0.76F, 0.36F);
        state.cloak.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();

        // Heavy armored shoulder pauldrons & swinging arms
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.translate(side * 0.42F, 1.28F, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-side * state.swingDeg));
            poseStack.translate(0.0F, -0.26F, 0.0F);
            poseStack.scale(0.22F, 0.62F, 0.22F);
            state.armor.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }

        // Hooded head + glowing emerald robotic visor eyes
        poseStack.pushPose();
        poseStack.translate(0.0F, 1.62F, 0.0F);
        poseStack.scale(0.46F, 0.46F, 0.46F);
        state.armor.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0F, 1.72F, -0.04F);
        poseStack.scale(0.52F, 0.34F, 0.50F);
        state.cloak.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0F, 1.62F, 0.22F);
        poseStack.scale(0.32F, 0.10F, 0.12F);
        state.visor.submit(poseStack, collector, 0x00F000F0, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();

        poseStack.popPose();
        super.submit(state, poseStack, collector, cameraState);
    }
}
