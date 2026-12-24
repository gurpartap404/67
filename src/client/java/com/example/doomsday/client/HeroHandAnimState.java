package com.example.doomsday.client;

import net.minecraft.util.Mth;

/**
 * Lightweight client-side animation timer driving first-person hand/item animations
 * in ItemInHandRendererAnimMixin whenever a hero activates a power or throws a weapon.
 */
public final class HeroHandAnimState {
    public enum AnimType {
        NONE,
        BEAM,
        THROW,
        SLAM,
        GUARD
    }

    private static AnimType active = AnimType.NONE;
    private static int elapsedTicks = 0;
    private static int durationTicks = 1;
    private static float shakeIntensity = 0.0F;

    private HeroHandAnimState() {}

    public static void trigger(AnimType type, int duration, float shake) {
        if (type == null || type == AnimType.NONE) return;
        active = type;
        elapsedTicks = 0;
        durationTicks = Math.max(1, duration);
        shakeIntensity = Math.max(0.0F, shake);
    }

    public static void reset() {
        active = AnimType.NONE;
        elapsedTicks = 0;
        durationTicks = 1;
        shakeIntensity = 0.0F;
    }

    public static void tick() {
        if (active == AnimType.NONE) return;
        elapsedTicks++;
        if (elapsedTicks >= durationTicks) {
            reset();
        }
    }

    public static boolean isActive() {
        return active != AnimType.NONE;
    }

    public static AnimType type() {
        return active;
    }

    public static float elapsed(float partialTick) {
        return elapsedTicks + partialTick;
    }

    public static float progress(float partialTick) {
        return Mth.clamp((elapsedTicks + partialTick) / (float) Math.max(1, durationTicks), 0.0F, 1.0F);
    }

    public static float shake(float partialTick) {
        float fade = 1.0F - progress(partialTick);
        return shakeIntensity * fade;
    }
}
