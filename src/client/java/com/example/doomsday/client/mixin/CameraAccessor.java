package com.example.doomsday.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes Camera.position directly to avoid getter-rename differences across 1.21.x mappings.
 */
@Mixin(Camera.class)
public interface CameraAccessor {
    @Accessor("position")
    Vec3 doomsdayheroes$getPosition();
}
