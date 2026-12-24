package com.example.doomsday.client;

import com.example.doomsday.network.SelectKitC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public class PowerMenuScreen extends Screen {
    public PowerMenuScreen() {
        super(Component.translatable("screen.doomsdayheroes.powers"));
    }

    @Override
    protected void init() {
        var s = DoomsdayHeroesClient.state;
        int count = (s == null ? 0 : s.unlocked().size()) + 1;
        int totalHeight = count * 24;
        int y = Math.max(46, (height - totalHeight) / 2);

        if (s != null) {
            Identifier activeId = s.active().orElse(null);
            for (Identifier id : s.unlocked()) {
                Component name = Component.translatable("kit." + id.getNamespace() + "." + id.getPath());
                Component label = id.equals(activeId)
                        ? Component.literal("> ").append(name).append(" <")
                        : name;
                add(label, Optional.of(id), y);
                y += 24;
            }
        }
        add(Component.translatable("screen.doomsdayheroes.off"), Optional.empty(), y);
    }

    private void add(Component label, Optional<Identifier> kit, int y) {
        addRenderableWidget(Button.builder(label, button -> {
            ClientPlayNetworking.send(new SelectKitC2S(kit));
            onClose();
        }).bounds(width / 2 - 80, y, 160, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 20, 0xFFFFFFFF);
        g.drawCenteredString(font, Component.translatable("screen.doomsdayheroes.controls"),
                width / 2, height - 24, 0xFFBBBBBB);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
