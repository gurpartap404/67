package com.example.doomsday.item;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.HumanTorchKit;
import com.example.doomsday.kit.InvisibleWomanKit;
import com.example.doomsday.kit.MrFantasticKit;
import com.example.doomsday.kit.ThingKit;
import com.example.doomsday.kit.ThorKit;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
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

    /** Marks auto-equipped Doom armor pieces so removing the mask/kit cleans them up safely. */
    public static final DataComponentType<Boolean> DOOM_SUMMONED = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, DoomsdayHeroes.id("doom_summoned"),
            DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    public static final ResourceKey<EquipmentAsset> DOOM_EQUIPMENT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, DoomsdayHeroes.id("doom"));
    public static final ResourceKey<EquipmentAsset> THOR_EQUIPMENT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, DoomsdayHeroes.id("thor"));
    public static final ResourceKey<EquipmentAsset> MR_FANTASTIC_EQUIPMENT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, DoomsdayHeroes.id("mr_fantastic"));
    public static final ResourceKey<EquipmentAsset> HUMAN_TORCH_EQUIPMENT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, DoomsdayHeroes.id("human_torch"));
    public static final ResourceKey<EquipmentAsset> INVISIBLE_WOMAN_EQUIPMENT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, DoomsdayHeroes.id("invisible_woman"));
    public static final ResourceKey<EquipmentAsset> THE_THING_EQUIPMENT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, DoomsdayHeroes.id("the_thing"));

    public static Item STORMBREAKER_SHARD;
    public static Item LATVERIAN_MASK;
    public static Item DOOM_CHESTPLATE;
    public static Item DOOM_LEGGINGS;
    public static Item DOOM_BOOTS;

    // Fantastic Four artifacts
    public static Item ELASTIC_SERUM;
    public static Item SOLAR_FLARE;
    public static Item PSIONIC_CORE;
    public static Item COSMIC_STONE;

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

        ResourceKey<Item> maskKey = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id("latverian_mask"));
        LATVERIAN_MASK = Registry.register(BuiltInRegistries.ITEM, maskKey,
                new LatverianMaskItem(new Item.Properties()
                        .setId(maskKey)
                        .stacksTo(1)
                        .component(KIT, DoomKit.ID)
                        .component(DataComponents.EQUIPPABLE, doomEquippable(EquipmentSlot.HEAD))
                        .component(DataComponents.ATTRIBUTE_MODIFIERS, armorAttrs(EquipmentSlotGroup.HEAD, "doom_head_armor", 4.0, 3.0))));

        DOOM_CHESTPLATE = registerDoomArmorPiece("doom_chestplate", EquipmentSlot.CHEST, EquipmentSlotGroup.CHEST, 9.0, 3.0);
        DOOM_LEGGINGS = registerDoomArmorPiece("doom_leggings", EquipmentSlot.LEGS, EquipmentSlotGroup.LEGS, 7.0, 3.0);
        DOOM_BOOTS = registerDoomArmorPiece("doom_boots", EquipmentSlot.FEET, EquipmentSlotGroup.FEET, 4.0, 3.0);

        // Non-consumable Fantastic Four artifacts
        ELASTIC_SERUM = registerArtifact("elastic_serum", MrFantasticKit.ID);
        SOLAR_FLARE = registerArtifact("solar_flare", HumanTorchKit.ID);
        PSIONIC_CORE = registerArtifact("psionic_core", InvisibleWomanKit.ID);
        COSMIC_STONE = registerArtifact("cosmic_stone", ThingKit.ID);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(STORMBREAKER_SHARD);
            entries.accept(LATVERIAN_MASK);
            entries.accept(ELASTIC_SERUM);
            entries.accept(SOLAR_FLARE);
            entries.accept(PSIONIC_CORE);
            entries.accept(COSMIC_STONE);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(STORMBREAKER_SHARD);
            entries.accept(LATVERIAN_MASK);
            entries.accept(DOOM_CHESTPLATE);
            entries.accept(DOOM_LEGGINGS);
            entries.accept(DOOM_BOOTS);
            entries.accept(ELASTIC_SERUM);
            entries.accept(SOLAR_FLARE);
            entries.accept(PSIONIC_CORE);
            entries.accept(COSMIC_STONE);
        });
    }

    private static Item registerArtifact(String name, Identifier kitId) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key,
                new ArtifactItem(new Item.Properties()
                        .setId(key)
                        .stacksTo(1)
                        .component(KIT, kitId), false));
    }

    private static Item registerDoomArmorPiece(String name, EquipmentSlot slot, EquipmentSlotGroup group,
                                               double armor, double toughness) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key,
                new Item(new Item.Properties()
                        .setId(key)
                        .stacksTo(1)
                        .component(DataComponents.EQUIPPABLE, doomEquippable(slot))
                        .component(DataComponents.ATTRIBUTE_MODIFIERS, armorAttrs(group, name + "_stats", armor, toughness))));
    }

    private static Equippable doomEquippable(EquipmentSlot slot) {
        return Equippable.builder(slot)
                .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
                .setAsset(DOOM_EQUIPMENT_ASSET)
                .setDispensable(true)
                .setSwappable(true)
                .setDamageOnHurt(false)
                .setEquipOnInteract(true)
                .build();
    }

    private static ItemAttributeModifiers armorAttrs(EquipmentSlotGroup group, String idPrefix,
                                                     double armor, double toughness) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR,
                        new AttributeModifier(DoomsdayHeroes.id(idPrefix + "_armor"), armor, AttributeModifier.Operation.ADD_VALUE),
                        group)
                .add(Attributes.ARMOR_TOUGHNESS,
                        new AttributeModifier(DoomsdayHeroes.id(idPrefix + "_toughness"), toughness, AttributeModifier.Operation.ADD_VALUE),
                        group)
                .build();
    }
}
