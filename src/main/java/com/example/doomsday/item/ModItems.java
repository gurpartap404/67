package com.example.doomsday.item;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.kit.ThorKit;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class ModItems {
    /** Which kit an artifact unlocks. */
    public static final DataComponentType<Identifier> KIT = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, DoomsdayHeroes.id("kit"),
            DataComponentType.<Identifier>builder()
                    .persistent(Identifier.CODEC)
                    .networkSynchronized(Identifier.STREAM_CODEC)
                    .build());

    public static void register() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id("stormbreaker_shard"));
        Item shard = Registry.register(BuiltInRegistries.ITEM, key,
                new ArtifactItem(new Item.Properties().setId(key).stacksTo(1).component(KIT, ThorKit.ID)));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> entries.accept(shard));
    }
}
