package com.example.doomsday.client;

import com.example.doomsday.network.OpenFastTravelS2C;
import com.example.doomsday.network.OpenWorldActionC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Sleek Fisk-style District Fast-Travel / Transit UI opened by interacting with
 * any Neo-Tokyo Fast-Travel Terminal beacon.
 */
public class FastTravelScreen extends Screen {
    private static final int CARD_W = 276;
    private static final int CARD_H = 42;
    private static final int GAP_Y = 8;

    private final OpenFastTravelS2C payload;
    private final List<DistrictCard> cards = new ArrayList<>();
    private float[] hoverAnim = new float[0];
    private int ticksOpen = 0;

    public FastTravelScreen(OpenFastTravelS2C payload) {
        super(Component.translatable("screen.doomsdayheroes.fast_travel"));
        this.payload = payload;
    }

    @Override
    protected void init() {
        cards.clear();
        List<OpenFastTravelS2C.TerminalEntry> list = payload.terminals();
        int totalH = list.size() * (CARD_H + GAP_Y);
        int startX = (width - CARD_W) / 2;
        int startY = Math.max(46, (height - totalH) / 2);

        for (int i = 0; i < list.size(); i++) {
            OpenFastTravelS2C.TerminalEntry t = list.get(i);
            boolean unlocked = (payload.unlockedMask() & t.bit()) != 0;
            boolean current = t.id().equals(payload.currentTerminalId());
            cards.add(new DistrictCard(startX, startY + i * (CARD_H + GAP_Y), CARD_W, CARD_H, t, unlocked, current));
        }
        hoverAnim = new float[cards.size()];
    }

    @Override
    public void tick() {
        ticksOpen++;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float openProgress = Math.min(1.0F, (ticksOpen + partialTick) / 7.0F);
        float ease = easeOutCubic(openProgress);

        g.fillGradient(0, 0, width, height,
                HeroTheme.withAlpha(0x050910, 0.78F * ease),
                HeroTheme.withAlpha(0x0B1624, 0.86F * ease));

        int titleY = Math.round(18 - (1.0F - ease) * 10.0F);
        g.drawCenteredString(font, title, width / 2, titleY, HeroTheme.withAlpha(0xFFFFFFFF, ease));
        int lineHalf = Math.round(78 * ease);
        g.fill(width / 2 - lineHalf, titleY + 12, width / 2 + lineHalf, titleY + 13,
                HeroTheme.withAlpha(0xFF42E8FF, 0.90F * ease));

        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < cards.size(); i++) {
            DistrictCard c = cards.get(i);
            float tStart = Math.min(0.4F, i * 0.06F);
            float cEase = easeOutCubic(Mth.clamp((openProgress - tStart) / (1.0F - tStart), 0.0F, 1.0F));
            boolean canClick = c.unlocked && !c.current;
            hoverAnim[i] = Mth.lerp(0.28F, hoverAnim[i], (canClick && c.contains(mouseX, mouseY)) ? 1.0F : 0.0F);
            float h = hoverAnim[i];

            int expand = Math.round(h * 2.5F);
            int slideY = Math.round((1.0F - cEase) * 14.0F);
            int x = c.x - expand;
            int y = c.y - expand + slideY;
            int w = c.w + expand * 2;
            int ch = c.h + expand * 2;

            int accent = c.unlocked ? c.entry.accentArgb() : 0xFF55606E;
            int bg = c.unlocked
                    ? HeroTheme.lerpColor(0xC00B131E, HeroTheme.withAlpha(accent, 0.30F), c.current ? 0.28F : h * 0.55F)
                    : 0xB00A0D12;
            int border = (c.current || h > 0.08F)
                    ? HeroTheme.lerpColor(accent, 0xFFFFFFFF, h * 0.40F)
                    : (c.unlocked ? HeroTheme.withAlpha(accent, 0.72F) : 0x70454F5E);

            PowerHud.drawBeveledPanel(g, x, y, w, ch,
                    HeroTheme.withAlpha(bg, 0.90F * cEase),
                    HeroTheme.withAlpha(border, cEase));
            g.fill(x + 2, y + 3, x + 5, y + ch - 3, HeroTheme.withAlpha(accent, cEase));

            String badge = c.current ? "HERE" : (c.unlocked ? "WARP" : "LOCKED");
            int badgeCol = c.current ? 0xFF32FF72 : (c.unlocked ? accent : 0xFF8894A4);
            g.drawString(font, c.entry.name(), x + 11, y + 6,
                    HeroTheme.withAlpha(c.unlocked ? 0xFFFFFFFF : 0xFF8C98A8, cEase), true);
            g.drawString(font, badge, x + w - font.width(badge) - 9, y + 6,
                    HeroTheme.withAlpha(badgeCol, cEase), true);

            String distStr = "";
            if (mc.player != null && c.unlocked) {
                double d = Math.sqrt(
                        Math.pow(mc.player.getX() - c.entry.x(), 2)
                                + Math.pow(mc.player.getZ() - c.entry.z(), 2));
                distStr = String.format("  •  %.0fm", d);
            }
            g.drawString(font, c.entry.subtitle() + distStr, x + 11, y + 20,
                    HeroTheme.withAlpha(0xFFB4C2D2, cEase), false);
            g.drawString(font, c.unlocked
                            ? (c.current ? "Current transit station" : "Click to fast-travel")
                            : "Visit this terminal in Neo-Tokyo to unlock",
                    x + 11, y + 30, HeroTheme.withAlpha(0xFF7D90A4, cEase), false);
        }

        g.drawCenteredString(font, "Click an unlocked district to warp  •  ESC to close",
                width / 2, height - 18, HeroTheme.withAlpha(0xFFB8C6D6, ease));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (DistrictCard c : cards) {
                if (c.unlocked && !c.current && c.contains(event.x(), event.y())) {
                    ClientPlayNetworking.send(new OpenWorldActionC2S("fast_travel", c.entry.id()));
                    onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }

    private record DistrictCard(
            int x, int y, int w, int h,
            OpenFastTravelS2C.TerminalEntry entry, boolean unlocked, boolean current
    ) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }
}
