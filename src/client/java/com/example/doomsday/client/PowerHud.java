package com.example.doomsday.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class PowerHud {
    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        var s = DoomsdayHeroesClient.state;
        if (s == null || s.active().isEmpty() || mc.options.hideGui) return;

        int x = 6, y = g.guiHeight() - 52;
        var id = s.active().get();
        g.drawString(mc.font, Component.translatable("kit." + id.getNamespace() + "." + id.getPath()), x, y, 0xFFFFFFFF, true);
        bar(g, x, y + 11, s.energy(), 0xFF3FA9F5);
        bar(g, x, y + 18, s.instability(), s.instability() >= 60 ? 0xFFFF3030 : 0xFF9B4DFF);

        String cd = s.primaryCooldown() == 0 ? "R ready" : "R " + (s.primaryCooldown() + 19) / 20 + "s";
        if (s.secondaryCooldown() > 0) cd += "  G " + (s.secondaryCooldown() + 19) / 20 + "s";
        g.drawString(mc.font, cd, x, y + 26, 0xFFFFFFFF, true);
    }

    private static void bar(GuiGraphics g, int x, int y, int value, int color) {
        g.fill(x, y, x + 100, y + 5, 0x90000000);
        g.fill(x, y, x + value, y + 5, color);
    }
}
