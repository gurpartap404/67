package com.example.doomsday.client;

import com.example.doomsday.DoomsdayHeroes;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ModKeys {
    public static KeyMapping PRIMARY;
    public static KeyMapping SECONDARY;
    public static KeyMapping TERTIARY;
    public static KeyMapping QUATERNARY;
    public static KeyMapping MENU;
    public static KeyMapping STORY_MENU;

    public static void register() {
        KeyMapping.Category category = KeyMapping.Category.register(DoomsdayHeroes.id("powers"));
        PRIMARY = key("primary", GLFW.GLFW_KEY_R, category);
        SECONDARY = key("secondary", GLFW.GLFW_KEY_G, category);
        TERTIARY = key("tertiary", GLFW.GLFW_KEY_V, category);
        QUATERNARY = key("quaternary", GLFW.GLFW_KEY_C, category);
        MENU = key("menu", GLFW.GLFW_KEY_K, category);
        STORY_MENU = key("story_menu", GLFW.GLFW_KEY_M, category);
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.doomsdayheroes." + name, InputConstants.Type.KEYSYM, code, category));
    }

    private ModKeys() {}
}
