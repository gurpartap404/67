package com.example.doomsday.client.vfx;

import net.minecraft.util.Mth;

/**
 * Decaying client-side camera screen shake accumulator driven by big hero impacts.
 * Uses symmetric high-frequency oscillations so player aim never drifts.
 */
public final class ScreenShakeState {
    private static float trauma = 0.0F;
    private static float prevTrauma = 0.0F;
    private static int ticks = 0;

    private ScreenShakeState() {}

    public static void addShake(float amount) {
        if (amount <= 0.0F) return;
        trauma = Mth.clamp(trauma + amount, 0.0F, 1.35F);
        prevTrauma = Math.max(prevTrauma, trauma);
    }

    public static void tick() {
        prevTrauma = trauma;
        if (trauma > 0.0F) {
            trauma = Math.max(0.0F, trauma * 0.80F - 0.015F);
            ticks++;
        } else {
            ticks = 0;
        }
    }

    public static void reset() {
        trauma = 0.0F;
        prevTrauma = 0.0F;
        ticks = 0;
    }

    public static float intensity(float partialTick) {
        float t = Mth.lerp(partialTick, prevTrauma, trauma);
        return t * t;
    }

    public static boolean isActive(float partialTick) {
        return intensity(partialTick) > 0.0005F;
    }

    public static float pitchDegrees(float partialTick) {
        float s = intensity(partialTick);
        float t = ticks + partialTick;
        return (Mth.sin(t * 2.9F) * 0.65F + Mth.cos(t * 4.7F) * 0.35F) * s * 2.6F;
    }

    public static float yawDegrees(float partialTick) {
        float s = intensity(partialTick);
        float t = ticks + partialTick;
        return (Mth.cos(t * 3.3F) * 0.6F + Mth.sin(t * 5.1F) * 0.4F) * s * 2.2F;
    }

    public static float rollDegrees(float partialTick) {
        float s = intensity(partialTick);
        float t = ticks + partialTick;
        return (Mth.sin(t * 3.8F + 1.1F) * 0.7F + Mth.sin(t * 6.3F) * 0.3F) * s * 3.0F;
    }
}
