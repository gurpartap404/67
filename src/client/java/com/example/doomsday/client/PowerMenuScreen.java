package com.example.doomsday.client;

import com.example.doomsday.network.SelectKitC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Snappy Fisk-style hero selector menu featuring:
 *  - Smooth fade-in and slide-in card animations
 *  - Per-card hover scale expansion & glowing hero-accent borders
 *  - Crisp beveled dark-glass comic cards (2-column grid for unlocked heroes + Powers Off card)
 *  - MC 1.21.11 MouseButtonEvent / KeyEvent input handling
 */
public class PowerMenuScreen extends Screen {
    private static final int CARD_W = 148;
    private static final int CARD_H = 34;
    private static final int GAP_X = 10;
    private static final int GAP_Y = 8;

    private final List<HeroCard> cards = new ArrayList<>();
    private float openProgress = 0.0F;
    private float[] hoverAnim = new float[0];
    private int ticksOpen = 0;

    public PowerMenuScreen() {
        super(Component.translatable("screen.doomsdayheroes.powers"));
    }

    @Override
    protected void init() {
        cards.clear();
        var s = DoomsdayHeroesClient.state;
        Identifier activeId = s != null ? s.active().orElse(null) : null;

        List<Identifier> unlocked = s != null ? s.unlocked() : List.of();
        int cols = unlocked.size() > 3 ? 2 : 1;
        int rows = Math.max(1, (unlocked.size() + cols - 1) / cols);
        int gridW = cols * CARD_W + (cols - 1) * GAP_X;
        int gridH = rows * CARD_H + (rows - 1) * GAP_Y;

        int startX = (width - gridW) / 2;
        int startY = Math.max(54, (height - (gridH + 34)) / 2);

        for (int i = 0; i < unlocked.size(); i++) {
            Identifier id = unlocked.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = startX + col * (CARD_W + GAP_X);
            int cy = startY + row * (CARD_H + GAP_Y);
            Component label = Component.translatable("kit." + id.getNamespace() + "." + id.getPath());
            cards.add(new HeroCard(cx, cy, CARD_W, CARD_H, label, Optional.of(id),
                    HeroTheme.of(id), id.equals(activeId), false));
        }

        // Bottom centered "Powers Off" toggle card
        int offW = Math.min(gridW, 176);
        int offX = (width - offW) / 2;
        int offY = startY + gridH + 10;
        if (unlocked.isEmpty()) {
            offY = height / 2 - 12;
        }
        cards.add(new HeroCard(offX, offY, offW, 24,
                Component.translatable("screen.doomsdayheroes.off"),
                Optional.empty(), HeroTheme.of(null), activeId == null, true));

        hoverAnim = new float[cards.size()];
    }

    @Override
    public void tick() {
        ticksOpen++;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Snappy smooth fade/slide open curve (~8 ticks)
        openProgress = Math.min(1.0F, (ticksOpen + partialTick) / 7.5F);
        float ease = easeOutCubic(openProgress);

        // Soft tinted translucent backdrop (no hard blackout)
        int topBg = HeroTheme.withAlpha(0x060A12, 0.72F * ease);
        int botBg = HeroTheme.withAlpha(0x0D1524, 0.80F * ease);
        g.fillGradient(0, 0, width, height, topBg, botBg);

        // Title header with subtle slide down & glowing underline
        Identifier activeId = DoomsdayHeroesClient.activeKit();
        HeroTheme headerTheme = HeroTheme.of(activeId);
        int titleY = Math.round(18 - (1.0F - ease) * 14.0F);
        g.drawCenteredString(font, title, width / 2, titleY, HeroTheme.withAlpha(0xFFFFFFFF, ease));
        int lineHalf = Math.round(68 * ease);
        g.fill(width / 2 - lineHalf, titleY + 12, width / 2 + lineHalf, titleY + 13,
                HeroTheme.withAlpha(headerTheme.accent, 0.88F * ease));

        // Animated comic hero cards
        for (int i = 0; i < cards.size(); i++) {
            HeroCard card = cards.get(i);
            float cardStart = Math.min(0.45F, i * 0.055F);
            float cardT = Mth.clamp((openProgress - cardStart) / (1.0F - cardStart), 0.0F, 1.0F);
            float cardEase = easeOutCubic(cardT);

            boolean hovered = card.contains(mouseX, mouseY);
            float targetHover = hovered ? 1.0F : 0.0F;
            hoverAnim[i] = Mth.lerp(0.28F, hoverAnim[i], targetHover);
            float h = hoverAnim[i];

            // Subtle expansion on hover + upward slide-in on open
            int expand = Math.round(h * 3.0F);
            int slideY = Math.round((1.0F - cardEase) * 16.0F);
            int x = card.x - expand;
            int y = card.y - expand + slideY;
            int w = card.w + expand * 2;
            int ch = card.h + expand * 2;

            int accent = card.isOff ? 0xFFFF5566 : card.theme.accent;
            int secondary = card.isOff ? 0xFFFFB0B8 : card.theme.secondary;

            int bg = card.active
                    ? HeroTheme.lerpColor(card.theme.darkTint, HeroTheme.withAlpha(accent, 0.42F), 0.30F + h * 0.25F)
                    : HeroTheme.lerpColor(0xC00B111A, HeroTheme.withAlpha(accent, 0.34F), h * 0.55F);
            bg = HeroTheme.withAlpha(bg, ((bg >>> 24) / 255.0F) * cardEase);

            int border = (card.active || h > 0.08F)
                    ? HeroTheme.lerpColor(accent, 0xFFFFFFFF, h * 0.40F)
                    : 0x90404D5E;
            border = HeroTheme.withAlpha(border, ((border >>> 24) / 255.0F) * cardEase);

            // Outer hover glow frame
            if (h > 0.04F || card.active) {
                float glowA = (card.active ? 0.32F : 0.0F) + h * 0.38F;
                PowerHud.drawBeveledPanel(g, x - 1, y - 1, w + 2, ch + 2,
                        0x00000000, HeroTheme.withAlpha(secondary, glowA * cardEase));
            }

            PowerHud.drawBeveledPanel(g, x, y, w, ch, bg, border);

            // Left vertical accent stripe
            if (!card.isOff) {
                g.fill(x + 2, y + 3, x + 5, y + ch - 3, HeroTheme.withAlpha(accent, (0.75F + 0.25F * h) * cardEase));
                // Monogram badge pill
                int badgeX = x + 9;
                int badgeY = y + (ch - 18) / 2;
                PowerHud.drawBeveledPanel(g, badgeX, badgeY, 20, 18,
                        HeroTheme.withAlpha(accent, (card.active ? 0.45F : 0.22F + h * 0.18F) * cardEase),
                        HeroTheme.withAlpha(secondary, 0.72F * cardEase));
                g.drawCenteredString(font, card.theme.badge, badgeX + 10, badgeY + 5,
                        HeroTheme.withAlpha(0xFFFFFFFF, cardEase));

                // Hero name
                int nameColor = card.active ? 0xFFFFFFFF : HeroTheme.lerpColor(0xFFDCE6F2, 0xFFFFFFFF, h);
                g.drawString(font, card.label, badgeX + 26, y + (ch / 2) - 8,
                        HeroTheme.withAlpha(nameColor, cardEase), true);

                // Subtle subtitle ("ACTIVE" or key hint)
                String sub = card.active ? "ACTIVE" : "CLICK TO EQUIP";
                int subColor = card.active ? secondary : HeroTheme.withAlpha(0x9CB0C4, 0.85F);
                g.drawString(font, sub, badgeX + 26, y + (ch / 2) + 2,
                        HeroTheme.withAlpha(subColor, cardEase), false);
            } else {
                int labelColor = HeroTheme.lerpColor(0xFFD5DCE6, 0xFFFFB8C0, h);
                g.drawCenteredString(font, card.label, x + w / 2, y + (ch - 8) / 2,
                        HeroTheme.withAlpha(labelColor, cardEase));
            }
        }

        // Bottom controls hint bar
        g.drawCenteredString(font, Component.translatable("screen.doomsdayheroes.controls"),
                width / 2, height - 20, HeroTheme.withAlpha(0xC2CDD9, ease));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            double mx = event.x();
            double my = event.y();
            for (HeroCard card : cards) {
                if (card.contains(mx, my)) {
                    ClientPlayNetworking.send(new SelectKitC2S(card.kit));
                    onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_K) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private static float easeOutCubic(float t) {
        float inv = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }

    private record HeroCard(
            int x, int y, int w, int h,
            Component label, Optional<Identifier> kit,
            HeroTheme theme, boolean active, boolean isOff
    ) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }
}
