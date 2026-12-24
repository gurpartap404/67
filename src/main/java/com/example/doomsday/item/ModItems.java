package com.example.doomsday.item;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.ThorKit;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class ModItems {
    /** Which kit an artifact unlocks. */
    public static final DataComponentType<Identifier> KIT = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, DoomsdayHeroes.id("kit"),
            DataComponentType.<Identifier>builder()
                    .persistent(Identifier.CODEC)
                    .networkSynchronized(Identifier.STREAM_CODEC)
                    .build());

    public static Item STORMBREAKER_SHARD;
    public static Item LATVERIAN_MASK;

    public static void register() {
        // 1.0 base player damage + 12.0 = 13.0 total base attack damage
        // 4.0 base attack speed - 2.6 = 1.4 attack speed
        ItemAttributeModifiers stormbreakerAttrs = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 12.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.6, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();

        ResourceKey<Item> stormKey = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id("stormbreaker_shard"));
        STORMBREAKER_SHARD = Registry.register(BuiltInRegistries.ITEM, stormKey,
                new StormbreakerItem(new Item.Properties()
                        .setId(stormKey)
                        .stacksTo(1)
                        .component(KIT, ThorKit.ID)
                        .component(DataComponents.ATTRIBUTE_MODIFIERS, stormbreakerAttrs)));

        ResourceKey<Item> maskKey = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id("latverian_mask"));
        LATVERIAN_MASK = Registry.register(BuiltInRegistries.ITEM, maskKey,
                new ArtifactItem(new Item.Properties()
                        .setId(maskKey)
                        .stacksTo(1)
                        .component(KIT, DoomKit.ID)));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(STORMBREAKER_SHARD);
            entries.accept(LATVERIAN_MASK);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(STORMBREAKER_SHARD);
            entries.accept(LATVERIAN_MASK);
        });
    }
}
