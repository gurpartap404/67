package com.example.doomsday.entity;

import com.example.doomsday.DoomsdayHeroes;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static EntityType<ThrownStormbreaker> THROWN_STORMBREAKER;
    public static EntityType<ThrownVibraniumShield> THROWN_VIBRANIUM_SHIELD;
    public static EntityType<ScarletWitchBoss> SCARLET_WITCH_BOSS;

    public static void register() {
        ResourceKey<EntityType<?>> stormKey = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("thrown_stormbreaker"));
        THROWN_STORMBREAKER = Registry.register(BuiltInRegistries.ENTITY_TYPE, stormKey,
                EntityType.Builder.<ThrownStormbreaker>of(ThrownStormbreaker::new, MobCategory.MISC)
                        .sized(0.6F, 0.6F)
                        .clientTrackingRange(6)
                        .updateInterval(2)
                        .build(stormKey));

        ResourceKey<EntityType<?>> shieldKey = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("thrown_vibranium_shield"));
        THROWN_VIBRANIUM_SHIELD = Registry.register(BuiltInRegistries.ENTITY_TYPE, shieldKey,
                EntityType.Builder.<ThrownVibraniumShield>of(ThrownVibraniumShield::new, MobCategory.MISC)
                        .sized(0.7F, 0.35F)
                        .clientTrackingRange(6)
                        .updateInterval(1)
                        .build(shieldKey));

        ResourceKey<EntityType<?>> witchKey = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("scarlet_witch_boss"));
        SCARLET_WITCH_BOSS = Registry.register(BuiltInRegistries.ENTITY_TYPE, witchKey,
                EntityType.Builder.<ScarletWitchBoss>of(ScarletWitchBoss::new, MobCategory.MONSTER)
                        .sized(0.6F, 1.95F)
                        .clientTrackingRange(10)
                        .build(witchKey));
        FabricDefaultAttributeRegistry.register(SCARLET_WITCH_BOSS, ScarletWitchBoss.createBossAttributes());
    }

    private ModEntities() {}
}
