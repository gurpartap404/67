package com.example.doomsday.client.render;

import com.example.doomsday.entity.DroneStrikerEntity;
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
 * Custom futuristic Cyber-Drone renderer for DroneStrikerEntity.
 * Completely replaces the old ZombieRenderer so aerial drones look like sleek hovering
 * armored machines with a glowing scanner core eye, side thruster pods, and spinning rotor blades.
 */
public class CyberDroneRenderer extends EntityRenderer<DroneStrikerEntity, CyberDroneRenderState> {
    private static final ItemStack CHASSIS_NORMAL = new ItemStack(Items.POLISHED_DEEPSLATE);
    private static final ItemStack CHASSIS_PRIME = new ItemStack(Items.NETHERITE_BLOCK);
    private static final ItemStack EYE_CYAN = new ItemStack(Items.SEA_LANTERN);
    private static final ItemStack EYE_CRIMSON = new ItemStack(Items.REDSTONE_BLOCK);
    private static final ItemStack EYE_PRIME = new ItemStack(Items.EMERALD_BLOCK);
    private static final ItemStack ROTOR_BLADE = new ItemStack(Items.IRON_BLOCK);
    private static final ItemStack POD_IRON = new ItemStack(Items.GRAY_CONCRETE);

    private final ItemModelResolver itemModelResolver;

    public CyberDroneRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.45F;
    }

    @Override
    public CyberDroneRenderState createRenderState() {
        return new CyberDroneRenderState();
    }

    @Override
    public void extractRenderState(DroneStrikerEntity entity, CyberDroneRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        String name = entity.getCustomName() != null ? entity.getCustomName().getString() : "";
        boolean isPrime = name.contains("Prime");
        boolean isCrimson = name.contains("Enforcer") || name.contains("Rift");

        this.itemModelResolver.updateForNonLiving(state.chassis, isPrime ? CHASSIS_PRIME : CHASSIS_NORMAL,
                ItemDisplayContext.FIXED, entity);
        this.itemModelResolver.updateForNonLiving(state.coreEye,
                isPrime ? EYE_PRIME : (isCrimson ? EYE_CRIMSON : EYE_CYAN),
                ItemDisplayContext.FIXED, entity);
        this.itemModelResolver.updateForNonLiving(state.rotor, ROTOR_BLADE, ItemDisplayContext.FIXED, entity);
        this.itemModelResolver.updateForNonLiving(state.sidePod, POD_IRON, ItemDisplayContext.FIXED, entity);

        float t = entity.tickCount + partialTick;
        state.spinDeg = t * 28.0F;
        state.bodyYaw = -entity.getYRot();
        state.bobY = 0.95F + Mth.sin(t * 0.14F) * 0.12F;
        state.scale = isPrime ? 1.38F : 1.0F;
    }

    @Override
    public void submit(CyberDroneRenderState state, PoseStack poseStack,
                       SubmitNodeCollector collector, CameraRenderState cameraState) {
        poseStack.pushPose();
        poseStack.translate(0.0F, state.bobY, 0.0F);
        poseStack.scale(state.scale, state.scale, state.scale);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.bodyYaw));

        // Main flattened armored drone chassis
        poseStack.pushPose();
        poseStack.scale(0.88F, 0.56F, 0.88F);
        state.chassis.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();

        // Fullbright glowing front scanner core eye
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, 0.34F);
        poseStack.scale(0.42F, 0.30F, 0.24F);
        state.coreEye.submit(poseStack, collector, 0x00F000F0, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();

        // Left & right armored thruster stabilizer pods
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.translate(side * 0.58F, -0.05F, 0.0F);
            poseStack.scale(0.28F, 0.30F, 0.62F);
            state.sidePod.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }

        // Spinning 4-blade horizontal top stabilizer rotor
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.36F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.spinDeg));
        for (int b = 0; b < 2; b++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(b * 90.0F));
            poseStack.scale(1.45F, 0.07F, 0.14F);
            state.rotor.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
        poseStack.popPose();

        // Bottom pulsing hover thruster glow
        poseStack.pushPose();
        poseStack.translate(0.0F, -0.34F, 0.0F);
        poseStack.scale(0.28F, 0.12F, 0.28F);
        state.coreEye.submit(poseStack, collector, 0x00F000F0, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();

        poseStack.popPose();
        super.submit(state, poseStack, collector, cameraState);
    }
}
