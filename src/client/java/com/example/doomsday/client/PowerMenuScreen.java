package com.example.doomsday.client;

import com.example.doomsday.network.SelectKitC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
        int y = 40;
        var s = DoomsdayHeroesClient.state;
        if (s != null) {
            for (Identifier id : s.unlocked()) {
                add(Component.translatable("kit." + id.getNamespace() + "." + id.getPath()), Optional.of(id), y);
                y += 24;
            }
        }
        add(Component.translatable("screen.doomsdayheroes.off"), Optional.empty(), y);
    }

    private void add(Component label, Optional<Identifier> kit, int y) {
        addRenderableWidget(Button.builder(label, button -> {
            ClientPlayNetworking.send(new SelectKitC2S(kit));
            onClose();
        }).bounds(width / 2 - 75, y, 150, 20).build());
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
