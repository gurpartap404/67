package com.example.doomsday.client.mixin;

import com.example.doomsday.client.vfx.VfxManager;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks the end of LevelRenderer.renderLevel (exact MC 1.21.11 10-arg signature)
 * to draw our fullbright additive & translucent procedural 3D VFX engine.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererVfxMixin {
    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void doomsdayheroes$renderVfx(
            GraphicsResourceAllocator allocator,
            DeltaTracker deltaTracker,
            boolean renderBlockOutline,
            Camera camera,
            Matrix4f positionMatrix,
            Matrix4f projectionMatrix,
            Matrix4f cullingProjectionMatrix,
            GpuBufferSlice fogBuffer,
            Vector4f fogColor,
            boolean renderSky,
            CallbackInfo ci) {
        Vec3 camPos = ((CameraAccessor) (Object) camera).doomsdayheroes$getPosition();
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(positionMatrix);
        VfxManager.render(poseStack, camPos, partialTick, Minecraft.getInstance().renderBuffers().bufferSource());
    }
}
