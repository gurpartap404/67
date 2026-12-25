package com.example.doomsday.client;

import com.example.doomsday.mission.MissionManager;
import com.example.doomsday.network.MissionActionC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
 * Fisk-style Story Mode Mission Menu (press M).
 * Shows all 4 Neo-Tokyo story missions with completion checkmarks, recommended heroes,
 * click-to-start cards, and an Abandon button when a mission is currently active.
 */
public class StoryMenuScreen extends Screen {
    private static final int CARD_W = 286;
    private static final int CARD_H = 42;
    private static final int GAP_Y = 8;

    private final List<MissionCard> cards = new ArrayList<>();
    private float[] hoverAnim = new float[0];
    private int ticksOpen = 0;

    public StoryMenuScreen() {
        super(Component.translatable("screen.doomsdayheroes.story"));
    }

    @Override
    protected void init() {
        cards.clear();
        var ms = DoomsdayHeroesClient.missionState;
        int completedMask = ms != null ? ms.completedMask() : 0;
        String activeId = (ms != null && ms.active()) ? ms.missionId() : "";

        int totalH = MissionManager.MISSIONS.size() * (CARD_H + GAP_Y) + 34;
        int startX = (width - CARD_W) / 2;
        int startY = Math.max(46, (height - totalH) / 2);

        for (int i = 0; i < MissionManager.MISSIONS.size(); i++) {
            MissionManager.MissionDef def = MissionManager.MISSIONS.get(i);
            int cy = startY + i * (CARD_H + GAP_Y);
            boolean done = (completedMask & def.bit()) != 0;
            boolean active = def.id().equals(activeId);
            cards.add(new MissionCard(startX, cy, CARD_W, CARD_H, def, done, active, false));
        }

        if (!activeId.isEmpty()) {
            int ay = startY + MissionManager.MISSIONS.size() * (CARD_H + GAP_Y) + 4;
            cards.add(new MissionCard(startX + 40, ay, CARD_W - 80, 22, null, false, false, true));
        }

        hoverAnim = new float[cards.size()];
    }

    @Override
    public void tick() {
        ticksOpen++;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float openProgress = Math.min(1.0F, (ticksOpen + partialTick) / 7.5F);
        float ease = easeOutCubic(openProgress);

        g.fillGradient(0, 0, width, height,
                HeroTheme.withAlpha(0x060910, 0.76F * ease),
                HeroTheme.withAlpha(0x0E1624, 0.84F * ease));

        int titleY = Math.round(18 - (1.0F - ease) * 12.0F);
        g.drawCenteredString(font, title, width / 2, titleY, HeroTheme.withAlpha(0xFFFFFFFF, ease));
        int lineHalf = Math.round(82 * ease);
        g.fill(width / 2 - lineHalf, titleY + 12, width / 2 + lineHalf, titleY + 13,
                HeroTheme.withAlpha(0xFF4CC4FF, 0.90F * ease));

        for (int i = 0; i < cards.size(); i++) {
            MissionCard c = cards.get(i);
            float tStart = Math.min(0.4F, i * 0.06F);
            float cEase = easeOutCubic(Mth.clamp((openProgress - tStart) / (1.0F - tStart), 0.0F, 1.0F));
            hoverAnim[i] = Mth.lerp(0.28F, hoverAnim[i], c.contains(mouseX, mouseY) ? 1.0F : 0.0F);
            float h = hoverAnim[i];

            int expand = Math.round(h * 2.5F);
            int slideY = Math.round((1.0F - cEase) * 14.0F);
            int x = c.x - expand;
            int y = c.y - expand + slideY;
            int w = c.w + expand * 2;
            int ch = c.h + expand * 2;

            if (c.isAbandon) {
                int bg = HeroTheme.lerpColor(0xC0200B10, 0xD045141E, h);
                int bd = HeroTheme.lerpColor(0xFFFF4655, 0xFFFFFFFF, h * 0.45F);
                PowerHud.drawBeveledPanel(g, x, y, w, ch,
                        HeroTheme.withAlpha(bg, 0.88F * cEase),
                        HeroTheme.withAlpha(bd, cEase));
                g.drawCenteredString(font, Component.translatable("screen.doomsdayheroes.abandon_mission"),
                        x + w / 2, y + 7, HeroTheme.withAlpha(0xFFFFD8DC, cEase));
                continue;
            }

            int accent = c.def.accentArgb();
            int bg = c.active
                    ? HeroTheme.lerpColor(0xC80E1B28, HeroTheme.withAlpha(accent, 0.35F), 0.35F + h * 0.25F)
                    : HeroTheme.lerpColor(0xC00B111A, HeroTheme.withAlpha(accent, 0.28F), h * 0.55F);
            int border = (c.active || h > 0.08F)
                    ? HeroTheme.lerpColor(accent, 0xFFFFFFFF, h * 0.42F)
                    : 0x90404D5E;
            PowerHud.drawBeveledPanel(g, x, y, w, ch,
                    HeroTheme.withAlpha(bg, 0.88F * cEase),
                    HeroTheme.withAlpha(border, cEase));

            g.fill(x + 2, y + 3, x + 5, y + ch - 3, HeroTheme.withAlpha(accent, cEase));

            String badge = c.active ? "ACTIVE" : (c.done ? "CLEARED" : "PLAY");
            int badgeCol = c.active ? accent : (c.done ? 0xFF32FF72 : 0xFFCBD6E2);
            g.drawString(font, c.def.title(), x + 11, y + 6, HeroTheme.withAlpha(0xFFFFFFFF, cEase), true);
            g.drawString(font, badge, x + w - font.width(badge) - 9, y + 6, HeroTheme.withAlpha(badgeCol, cEase), true);

            String meta = c.def.location() + "  •  " + c.def.recommended();
            g.drawString(font, meta, x + 11, y + 20, HeroTheme.withAlpha(0xFFB4C2D2, cEase), false);
            g.drawString(font, "Click to launch mission", x + 11, y + 30, HeroTheme.withAlpha(0xFF7D90A4, cEase), false);
        }

        g.drawCenteredString(font, "Press M or ESC to close  •  Commands: /doom mission",
                width / 2, height - 18, HeroTheme.withAlpha(0xFFB8C6D6, ease));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (MissionCard c : cards) {
                if (c.contains(event.x(), event.y())) {
                    if (c.isAbandon) {
                        ClientPlayNetworking.send(new MissionActionC2S("abandon", ""));
                    } else {
                        ClientPlayNetworking.send(new MissionActionC2S("start", c.def.id()));
                    }
                    onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_M) {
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

    private record MissionCard(
            int x, int y, int w, int h,
            MissionManager.MissionDef def, boolean done, boolean active, boolean isAbandon
    ) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }
}
