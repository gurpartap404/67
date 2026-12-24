package com.example.doomsday.client;

import com.example.doomsday.client.vfx.ContinuousBeamRenderer;
import com.example.doomsday.power.AbilitySlot;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Fisk's Superheroes inspired animated HUD:
 *  - Compact vertical stack of beveled dark-glass ability chips (R, G, V, C) anchored bottom-left
 *  - Smooth frame-interpolated vertical cooldown drain fill + ready pulse/glow flash
 *  - Active hold indicator with animated pulsing border for continuous beams/powers
 *  - Slim lerped Energy & Instability bars with hero-themed accents
 *  - Slide-in/fade-out suit-up toast banner when switching kits
 */
final class PowerHud {
    private static final String[] KEY_LABELS = {"R", "G", "V", "C"};
    private static final AbilitySlot[] SLOTS = AbilitySlot.values();

    private static final int[] prevCooldown = new int[4];
    private static final int[] currCooldown = new int[4];
    private static final int[] maxCooldown = {1, 1, 1, 1};
    private static final float[] readyFlash = new float[4];

    private static float smoothEnergy = 100.0F;
    private static float smoothInstability = 0.0F;
    private static Identifier lastKitId = null;

    // Suit-up transition toast banner
    private static Identifier bannerKitId = null;
    private static boolean bannerIsOff = false;
    private static int bannerTicks = 0;
    private static final int BANNER_DURATION = 50;

    private static int uiTicks = 0;

    private PowerHud() {}

    static void onKitChanged(Identifier nextKit) {
        if (nextKit == null && lastKitId == null) return;
        if (nextKit != null && nextKit.equals(lastKitId)) return;

        lastKitId = nextKit;
        bannerKitId = nextKit;
        bannerIsOff = (nextKit == null);
        bannerTicks = BANNER_DURATION;
        for (int i = 0; i < 4; i++) {
            prevCooldown[i] = 0;
            currCooldown[i] = 0;
            maxCooldown[i] = 1;
            readyFlash[i] = nextKit != null ? 0.85F : 0.0F;
        }
    }

    static void tick() {
        uiTicks++;
        if (bannerTicks > 0) bannerTicks--;

        var s = DoomsdayHeroesClient.state;
        if (s != null) {
            // Smooth exponential lerp for sleek non-snappy bars
            smoothEnergy = Mth.lerp(0.28F, smoothEnergy, s.energy());
            smoothInstability = Mth.lerp(0.28F, smoothInstability, s.instability());

            int[] targetCds = {s.primaryCooldown(), s.secondaryCooldown(), s.tertiaryCooldown(), s.quaternaryCooldown()};
            for (int i = 0; i < 4; i++) {
                prevCooldown[i] = currCooldown[i];
                int next = targetCds[i];
                if (next > currCooldown[i]) {
                    maxCooldown[i] = Math.max(next, maxCooldown[i]);
                }
                if (currCooldown[i] > 0 && next == 0) {
                    readyFlash[i] = 1.0F; // Trigger crisp ready pulse flash!
                }
                currCooldown[i] = next;
                if (readyFlash[i] > 0.0F) {
                    readyFlash[i] = Math.max(0.0F, readyFlash[i] - 0.085F);
                }
                if (next == 0) {
                    maxCooldown[i] = Math.max(1, maxCooldown[i]);
                }
            }
        }
    }

    static void reset() {
        lastKitId = null;
        bannerKitId = null;
        bannerIsOff = false;
        bannerTicks = 0;
        smoothEnergy = 100.0F;
        smoothInstability = 0.0F;
        for (int i = 0; i < 4; i++) {
            prevCooldown[i] = 0;
            currCooldown[i] = 0;
            maxCooldown[i] = 1;
            readyFlash[i] = 0.0F;
        }
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;

        float partial = delta.getGameTimeDeltaPartialTick(false);
        float time = uiTicks + partial;

        // Always allow the suit-up/deactivation banner toast to finish animating
        if (bannerTicks > 0) {
            renderSuitUpBanner(g, mc, partial);
        }

        var s = DoomsdayHeroesClient.state;
        if (s == null || s.active().isEmpty()) return;

        Identifier kitId = s.active().get();
        HeroTheme theme = HeroTheme.of(kitId);
        boolean highInstability = smoothInstability >= 58.0F;

        int chipW = 112;
        int chipH = 18;
        int gap = 3;
        int stackH = 4 * chipH + 3 * gap;
        int x = 10;
        int topY = g.guiHeight() - stackH - 38;

        // Compact bottom-left vertical stack of Fisk-style beveled ability chips (R, G, V, C)
        for (int i = 0; i < 4; i++) {
            int cy = topY + i * (chipH + gap);
            boolean activeHold = isSlotActiveHold(SLOTS[i]);
            drawAbilityChip(g, mc, x, cy, chipW, chipH, i, theme, partial, time, activeHold);
        }

        // Sleek compact Hero Header + lerped Energy / Instability bars below the chip stack
        int barPanelY = topY + stackH + 5;
        drawBeveledPanel(g, x, barPanelY, chipW, 25, 0xB80B1018, HeroTheme.withAlpha(theme.accent, 0.72F));

        Component heroName = Component.translatable("kit." + kitId.getNamespace() + "." + kitId.getPath());
        int titleColor = highInstability
                ? HeroTheme.lerpColor(0xFFFF8844, 0xFFFFE066, 0.5F + 0.5F * Mth.sin(time * 0.45F))
                : 0xFFF4F9FF;
        g.drawString(mc.font, heroName, x + 5, barPanelY + 3, titleColor, true);

        // Energy slim bar
        int bx = x + 5;
        int bw = chipW - 10;
        drawSlimBar(g, bx, barPanelY + 13, bw, 3, smoothEnergy / 100.0F, theme.accent, 0x88000000);

        // Instability slim bar
        int instColor = highInstability
                ? HeroTheme.lerpColor(0xFFFF3838, 0xFFFFB240, 0.5F + 0.5F * Mth.sin(time * 0.55F))
                : 0xFF9B5CFF;
        drawSlimBar(g, bx, barPanelY + 18, bw, 3, smoothInstability / 100.0F, instColor, 0x88000000);
    }

    private static boolean isSlotActiveHold(AbilitySlot slot) {
        if (slot == AbilitySlot.PRIMARY && DoomsdayHeroesClient.isPrimaryBeamHeld()) return true;
        return ContinuousBeamRenderer.isLocalBeamActive(slot);
    }

    private static void drawAbilityChip(GuiGraphics g, Minecraft mc, int x, int y, int w, int h,
                                        int idx, HeroTheme theme, float partial, float time, boolean activeHold) {
        float cdInterp = Mth.lerp(partial, prevCooldown[idx], currCooldown[idx]);
        float cdFrac = cdInterp <= 0.05F ? 0.0F : Mth.clamp(cdInterp / (float) Math.max(1, maxCooldown[idx]), 0.0F, 1.0F);
        boolean ready = currCooldown[idx] <= 0;
        float flash = Math.max(0.0F, readyFlash[idx] - partial * 0.085F);

        float pulse = activeHold ? (0.55F + 0.45F * Mth.sin(time * 0.85F)) : 0.0F;
        int bg = activeHold
                ? HeroTheme.lerpColor(theme.darkTint, HeroTheme.withAlpha(theme.accent, 0.52F), 0.35F + 0.25F * pulse)
                : (ready ? 0xB80C121B : 0xB0090C12);
        int border = activeHold
                ? HeroTheme.lerpColor(theme.accent, 0xFFFFFFFF, 0.45F * pulse)
                : (flash > 0.01F
                ? HeroTheme.lerpColor(HeroTheme.withAlpha(theme.accent, 0.85F), 0xFFFFFFFF, flash)
                : (ready ? HeroTheme.withAlpha(theme.accent, 0.72F) : 0x70505C6B));

        drawBeveledPanel(g, x, y, w, h, bg, border);

        // Smooth vertical/horizontal cooldown progress fill draining inside the chip
        if (cdFrac > 0.005F) {
            int fillH = Math.max(1, Math.round((h - 2) * cdFrac));
            int top = y + h - 1 - fillH;
            g.fill(x + 1, top, x + w - 1, y + h - 1, HeroTheme.withAlpha(theme.accent, 0.28F));
            // Crisp leading edge line
            g.fill(x + 1, top, x + w - 1, top + 1, HeroTheme.withAlpha(theme.secondary, 0.65F));
        }

        // Ready pulse/glow flash overlay
        if (flash > 0.01F) {
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, HeroTheme.withAlpha(theme.secondary, flash * 0.38F));
        }

        // Active hold subtle glowing outer accent bar
        if (activeHold) {
            g.fill(x - 2, y + 2, x - 1, y + h - 2, HeroTheme.withAlpha(theme.secondary, 0.65F + 0.35F * pulse));
        }

        // Left beveled keybind badge box ([R], [G], [V], [C])
        int badgeW = 16;
        int badgeBg = activeHold ? theme.accent : (ready ? HeroTheme.withAlpha(theme.accent, 0.28F) : 0x60202834);
        g.fill(x + 2, y + 2, x + 2 + badgeW, y + h - 2, badgeBg);
        int keyColor = activeHold ? 0xFF0A1018 : (ready ? 0xFFFFFFFF : 0xFF8B96A8);
        g.drawCenteredString(mc.font, KEY_LABELS[idx], x + 2 + badgeW / 2, y + 5, keyColor);

        // Ability name (compact, truncated smoothly if long)
        String name = Component.translatable(theme.abilityKey(SLOTS[idx])).getString();
        int maxNameW = w - badgeW - (ready ? 14 : 30);
        if (mc.font.width(name) > maxNameW) {
            name = mc.font.plainSubstrByWidth(name, Math.max(12, maxNameW - 6)) + "..";
        }
        int textColor = activeHold ? 0xFFFFFFFF : (ready ? 0xFFEAF2FA : 0xFF9AA4B2);
        g.drawString(mc.font, name, x + badgeW + 6, y + 5, textColor, true);

        // Right-side numeric cooldown countdown or active dot
        if (!ready) {
            float secs = Math.max(0.1F, cdInterp / 20.0F);
            String cdText = secs >= 10.0F ? String.format("%.0fs", secs) : String.format("%.1fs", secs);
            g.drawString(mc.font, cdText, x + w - mc.font.width(cdText) - 4, y + 5, 0xFFFFCA66, true);
        } else if (activeHold) {
            g.fill(x + w - 7, y + 7, x + w - 4, y + 10, 0xFFFFFFFF);
        }
    }

    private static void renderSuitUpBanner(GuiGraphics g, Minecraft mc, float partial) {
        float life = (bannerTicks - partial) / (float) BANNER_DURATION;
        float alpha;
        float slideY;
        if (life > 0.80F) {
            // Fast snappy slide in
            float t = (1.0F - life) / 0.20F;
            alpha = easeOut(t);
            slideY = (1.0F - easeOut(t)) * -18.0F;
        } else if (life < 0.25F) {
            // Clean fade out
            alpha = Math.max(0.0F, life / 0.25F);
            slideY = (1.0F - alpha) * -8.0F;
        } else {
            alpha = 1.0F;
            slideY = 0.0F;
        }
        if (alpha <= 0.02F) return;

        HeroTheme theme = HeroTheme.of(bannerKitId);
        Component label = bannerIsOff
                ? Component.translatable("screen.doomsdayheroes.off")
                : Component.translatable("kit." + bannerKitId.getNamespace() + "." + bannerKitId.getPath());
        int bw = Math.max(128, mc.font.width(label) + 34);
        int bh = 22;
        int bx = (g.guiWidth() - bw) / 2;
        int by = Math.round(14 + slideY);

        drawBeveledPanel(g, bx, by, bw, bh,
                HeroTheme.withAlpha(0x0B1018, 0.82F * alpha),
                HeroTheme.withAlpha(theme.accent, 0.90F * alpha));
        // Sleek accent underline expanding across center
        int lineHalf = Math.round((bw - 12) * 0.5F * alpha);
        int mid = bx + bw / 2;
        g.fill(mid - lineHalf, by + bh - 2, mid + lineHalf, by + bh - 1,
                HeroTheme.withAlpha(theme.secondary, 0.95F * alpha));
        g.drawCenteredString(mc.font, label, mid, by + 7,
                HeroTheme.withAlpha(0xFFFFFFFF, alpha));
    }

    static void drawBeveledPanel(GuiGraphics g, int x, int y, int w, int h, int bg, int border) {
        // Cut-corner comic bevel (1px chamfered corners)
        g.fill(x + 1, y, x + w - 1, y + h, bg);
        g.fill(x, y + 1, x + 1, y + h - 1, bg);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, bg);
        // Top & bottom border
        g.fill(x + 1, y, x + w - 1, y + 1, border);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, border);
        // Left & right border
        g.fill(x, y + 1, x + 1, y + h - 1, border);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
    }

    private static void drawSlimBar(GuiGraphics g, int x, int y, int w, int h, float frac, int fill, int track) {
        frac = Mth.clamp(frac, 0.0F, 1.0F);
        g.fill(x, y, x + w, y + h, track);
        int fw = Math.round(w * frac);
        if (fw > 0) {
            g.fill(x, y, x + fw, y + h, fill);
            // Crisp specular top highlight strip
            g.fill(x, y, x + fw, y + 1, HeroTheme.lerpColor(fill, 0xFFFFFFFF, 0.45F));
        }
    }

    private static float easeOut(float t) {
        float inv = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }
}
