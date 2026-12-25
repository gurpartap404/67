package com.example.doomsday;

import com.example.doomsday.command.DoomCommands;
import com.example.doomsday.entity.ModEntities;
import com.example.doomsday.item.ModItems;
import com.example.doomsday.kit.CaptainAmericaKit;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.HumanTorchKit;
import com.example.doomsday.kit.InvisibleWomanKit;
import com.example.doomsday.kit.IronManKit;
import com.example.doomsday.kit.MrFantasticKit;
import com.example.doomsday.kit.ScarletWitchKit;
import com.example.doomsday.kit.SpiderManKit;
import com.example.doomsday.kit.ThingKit;
import com.example.doomsday.kit.ThorKit;
import com.example.doomsday.mission.MissionManager;
import com.example.doomsday.network.ModNetworking;
import com.example.doomsday.power.KitRegistry;
import com.example.doomsday.power.PowerManager;
import com.example.doomsday.world.NeoTokyoChunkGenerator;
import com.example.doomsday.world.NeoTokyoStructures;
import com.example.doomsday.world.OrbitalCitadelChunkGenerator;
import com.example.doomsday.world.WorldEventManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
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
        KitRegistry.register(new MrFantasticKit());
        KitRegistry.register(new HumanTorchKit());
        KitRegistry.register(new InvisibleWomanKit());
        KitRegistry.register(new ThingKit());
        KitRegistry.register(new IronManKit());
        KitRegistry.register(new CaptainAmericaKit());
        KitRegistry.register(new SpiderManKit());
        KitRegistry.register(new ScarletWitchKit());
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("neo_tokyo"), NeoTokyoChunkGenerator.CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("orbital_citadel"), OrbitalCitadelChunkGenerator.CODEC);
        ModEntities.register();
        ModItems.register();
        ModNetworking.register();
        PowerManager.register();
        MissionManager.register();
        WorldEventManager.register();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> NeoTokyoStructures.resetSessionCache());
        DoomCommands.register();
    }
}
