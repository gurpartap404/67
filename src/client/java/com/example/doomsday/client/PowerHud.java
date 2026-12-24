package com.example.doomsday.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class PowerHud {
    private static final int READY_COLOR = 0xFF55FF88;
    private static final int COOLDOWN_COLOR = 0xFFFFB84D;

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        var s = DoomsdayHeroesClient.state;
        if (s == null || s.active().isEmpty() || mc.options.hideGui) return;

        int x = 6, y = g.guiHeight() - 56;
        var id = s.active().get();
        boolean highInstability = s.instability() >= 60;

        Component title = Component.translatable("kit." + id.getNamespace() + "." + id.getPath());
        g.drawString(mc.font, title, x, y, highInstability ? 0xFFFF9966 : 0xFFFFFFFF, true);

        bar(g, x, y + 11, s.energy(), 0xFF3FA9F5);
        bar(g, x, y + 18, s.instability(), highInstability ? 0xFFFF3030 : 0xFF9B4DFF);

        int slotY = y + 27;
        int cursor = x;
        cursor = drawSlot(g, mc, cursor, slotY, "R", s.primaryCooldown());
        cursor = drawSlot(g, mc, cursor + 8, slotY, "G", s.secondaryCooldown());
        cursor = drawSlot(g, mc, cursor + 8, slotY, "V", s.tertiaryCooldown());
        drawSlot(g, mc, cursor + 8, slotY, "C", s.quaternaryCooldown());
    }

    private static int drawSlot(GuiGraphics g, Minecraft mc, int x, int y, String key, int ticks) {
        String text = ticks <= 0 ? key + " ready" : key + " " + ((ticks + 19) / 20) + "s";
        g.drawString(mc.font, text, x, y, ticks <= 0 ? READY_COLOR : COOLDOWN_COLOR, true);
        return x + mc.font.width(text);
    }

    private static void bar(GuiGraphics g, int x, int y, int value, int color) {
        int clamped = Math.max(0, Math.min(100, value));
        g.fill(x, y, x + 100, y + 5, 0x90000000);
        g.fill(x, y, x + clamped, y + 5, color);
    }
}
