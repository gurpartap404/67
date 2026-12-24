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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

public final class ModItems {
    /** Which kit an artifact unlocks. */
    public static final DataComponentType<Identifier> KIT = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, DoomsdayHeroes.id("kit"),
            DataComponentType.<Identifier>builder()
                    .persistent(Identifier.CODEC)
                    .networkSynchronized(Identifier.STREAM_CODEC)
                    .build());

    public static final ResourceKey<EquipmentAsset> DOOM_EQUIPMENT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, DoomsdayHeroes.id("doom"));

    public static Item STORMBREAKER_SHARD;
    public static Item LATVERIAN_MASK;

    public static void register() {
        // 1.0 base player damage + 20.0 = 21.0 total base attack damage
        // 4.0 base attack speed - 2.4 = 1.6 attack speed
        ItemAttributeModifiers stormbreakerAttrs = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 20.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();

        ResourceKey<Item> stormKey = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id("stormbreaker_shard"));
        STORMBREAKER_SHARD = Registry.register(BuiltInRegistries.ITEM, stormKey,
                new StormbreakerItem(new Item.Properties()
                        .setId(stormKey)
                        .stacksTo(1)
                        .component(KIT, ThorKit.ID)
                        .component(DataComponents.ATTRIBUTE_MODIFIERS, stormbreakerAttrs)));

        Equippable doomEquippable = Equippable.builder(EquipmentSlot.HEAD)
                .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
                .setAsset(DOOM_EQUIPMENT_ASSET)
                .setDispensable(true)
                .setSwappable(true)
                .setDamageOnHurt(false)
                .setEquipOnInteract(true)
                .build();

        ResourceKey<Item> maskKey = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id("latverian_mask"));
        LATVERIAN_MASK = Registry.register(BuiltInRegistries.ITEM, maskKey,
                new LatverianMaskItem(new Item.Properties()
                        .setId(maskKey)
                        .stacksTo(1)
                        .component(KIT, DoomKit.ID)
                        .component(DataComponents.EQUIPPABLE, doomEquippable)));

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
