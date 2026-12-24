package com.example.doomsday;

import com.example.doomsday.entity.ModEntities;
import com.example.doomsday.item.ModItems;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.ThorKit;
import com.example.doomsday.network.ModNetworking;
import com.example.doomsday.power.KitRegistry;
import com.example.doomsday.power.PowerManager;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class DoomsdayHeroes implements ModInitializer {
    public static final String MOD_ID = "doomsdayheroes";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        KitRegistry.register(new ThorKit());
        KitRegistry.register(new DoomKit());
        ModEntities.register();
        ModItems.register();
        ModNetworking.register();
        PowerManager.register();
    }
}
