package com.example.doomsday.item;

import com.example.doomsday.DoomsdayHeroes;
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
import net.minecraft.world.item.equipment.Equippable;

public final class ModItems {
    /** Which kit an artifact unlocks. */
    public static final DataComponentType<Identifier> KIT = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, DoomsdayHeroes.id("kit"),
            DataComponentType.<Identifier>builder()
                    .persistent(Identifier.CODEC)
                    .networkSynchronized(Identifier.STREAM_CODEC)
                    .build());

    /** Marks legacy auto-equipped Doom armor pieces so existing saves clean them up safely. */
    public static final DataComponentType<Boolean> DOOM_SUMMONED = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, DoomsdayHeroes.id("doom_summoned"),
            DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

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

    // Phase 3 artifacts
    public static Item NANOTECH_NODE;
    public static Item SUPER_SOLDIER_SERUM;
    public static Item VIBRANIUM_SHIELD;

    // Phase 4 artifacts & Orbital Citadel key
    public static Item WEB_SHOOTER_CORE;
    public static Item CHAOS_PRISM;
    public static Item CITADEL_PORTAL_KEY;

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

        // Non-consumable hero artifacts (Fantastic Four + Phase 3 + Phase 4)
        ELASTIC_SERUM = registerArtifact("elastic_serum", MrFantasticKit.ID);
        SOLAR_FLARE = registerArtifact("solar_flare", HumanTorchKit.ID);
        PSIONIC_CORE = registerArtifact("psionic_core", InvisibleWomanKit.ID);
        COSMIC_STONE = registerArtifact("cosmic_stone", ThingKit.ID);
        NANOTECH_NODE = registerArtifact("nanotech_node", IronManKit.ID);
        SUPER_SOLDIER_SERUM = registerArtifact("super_soldier_serum", CaptainAmericaKit.ID);
        WEB_SHOOTER_CORE = registerArtifact("web_shooter_core", SpiderManKit.ID);
        CHAOS_PRISM = registerArtifact("chaos_prism", ScarletWitchKit.ID);

        ResourceKey<Item> citadelKey = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id("citadel_portal_key"));
        CITADEL_PORTAL_KEY = Registry.register(BuiltInRegistries.ITEM, citadelKey,
                new CitadelPortalKeyItem(new Item.Properties()
                        .setId(citadelKey)
                        .stacksTo(1)));

        ItemAttributeModifiers shieldAttrs = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 8.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -1.8, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();

        ResourceKey<Item> shieldKey = ResourceKey.create(Registries.ITEM, DoomsdayHeroes.id("vibranium_shield"));
        VIBRANIUM_SHIELD = Registry.register(BuiltInRegistries.ITEM, shieldKey,
                new VibraniumShieldItem(new Item.Properties()
                        .setId(shieldKey)
                        .stacksTo(1)
                        .component(KIT, CaptainAmericaKit.ID)
                        .component(DataComponents.ATTRIBUTE_MODIFIERS, shieldAttrs)));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(STORMBREAKER_SHARD);
            entries.accept(LATVERIAN_MASK);
            entries.accept(ELASTIC_SERUM);
            entries.accept(SOLAR_FLARE);
            entries.accept(PSIONIC_CORE);
            entries.accept(COSMIC_STONE);
            entries.accept(NANOTECH_NODE);
            entries.accept(SUPER_SOLDIER_SERUM);
            entries.accept(VIBRANIUM_SHIELD);
            entries.accept(WEB_SHOOTER_CORE);
            entries.accept(CHAOS_PRISM);
            entries.accept(CITADEL_PORTAL_KEY);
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
            entries.accept(NANOTECH_NODE);
            entries.accept(SUPER_SOLDIER_SERUM);
            entries.accept(VIBRANIUM_SHIELD);
            entries.accept(WEB_SHOOTER_CORE);
            entries.accept(CHAOS_PRISM);
            entries.accept(CITADEL_PORTAL_KEY);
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
        // No fake equipment asset layer — real 64x64 skins replace the player model via AbstractClientPlayerSkinMixin
        return Equippable.builder(slot)
                .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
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
