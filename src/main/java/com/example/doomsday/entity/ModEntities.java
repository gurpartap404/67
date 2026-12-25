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
    public static EntityType<CityCivilianEntity> CITY_CIVILIAN;
    public static EntityType<DoombotEntity> DOOMBOT;
    public static EntityType<DroneStrikerEntity> DRONE_STRIKER;
    public static EntityType<DoctorDoomBoss> DOCTOR_DOOM_BOSS;
    public static EntityType<TransitTerminalEntity> TRANSIT_TERMINAL;
    public static EntityType<InfinityShardEntity> INFINITY_SHARD;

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

        ResourceKey<EntityType<?>> civKey = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("city_civilian"));
        CITY_CIVILIAN = Registry.register(BuiltInRegistries.ENTITY_TYPE, civKey,
                EntityType.Builder.<CityCivilianEntity>of(CityCivilianEntity::new, MobCategory.CREATURE)
                        .sized(0.6F, 1.95F)
                        .clientTrackingRange(10)
                        .build(civKey));
        FabricDefaultAttributeRegistry.register(CITY_CIVILIAN, CityCivilianEntity.createCivilianAttributes());

        ResourceKey<EntityType<?>> botKey = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("doombot"));
        DOOMBOT = Registry.register(BuiltInRegistries.ENTITY_TYPE, botKey,
                EntityType.Builder.<DoombotEntity>of(DoombotEntity::new, MobCategory.MONSTER)
                        .sized(0.6F, 1.95F)
                        .clientTrackingRange(10)
                        .build(botKey));
        FabricDefaultAttributeRegistry.register(DOOMBOT, DoombotEntity.createDoombotAttributes());

        ResourceKey<EntityType<?>> droneKey = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("drone_striker"));
        DRONE_STRIKER = Registry.register(BuiltInRegistries.ENTITY_TYPE, droneKey,
                EntityType.Builder.<DroneStrikerEntity>of(DroneStrikerEntity::new, MobCategory.MONSTER)
                        .sized(0.75F, 1.85F)
                        .clientTrackingRange(12)
                        .build(droneKey));
        FabricDefaultAttributeRegistry.register(DRONE_STRIKER, DroneStrikerEntity.createDroneAttributes());

        ResourceKey<EntityType<?>> doomKey = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("doctor_doom_boss"));
        DOCTOR_DOOM_BOSS = Registry.register(BuiltInRegistries.ENTITY_TYPE, doomKey,
                EntityType.Builder.<DoctorDoomBoss>of(DoctorDoomBoss::new, MobCategory.MONSTER)
                        .sized(0.65F, 2.05F)
                        .clientTrackingRange(12)
                        .build(doomKey));
        FabricDefaultAttributeRegistry.register(DOCTOR_DOOM_BOSS, DoctorDoomBoss.createDoomBossAttributes());

        ResourceKey<EntityType<?>> terminalKey = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("transit_terminal"));
        TRANSIT_TERMINAL = Registry.register(BuiltInRegistries.ENTITY_TYPE, terminalKey,
                EntityType.Builder.<TransitTerminalEntity>of(TransitTerminalEntity::new, MobCategory.MISC)
                        .sized(0.75F, 2.05F)
                        .clientTrackingRange(10)
                        .build(terminalKey));
        FabricDefaultAttributeRegistry.register(TRANSIT_TERMINAL, TransitTerminalEntity.createTerminalAttributes());

        ResourceKey<EntityType<?>> shardKey = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("infinity_shard"));
        INFINITY_SHARD = Registry.register(BuiltInRegistries.ENTITY_TYPE, shardKey,
                EntityType.Builder.<InfinityShardEntity>of(InfinityShardEntity::new, MobCategory.MISC)
                        .sized(0.55F, 0.85F)
                        .clientTrackingRange(10)
                        .updateInterval(4)
                        .build(shardKey));
    }

    private ModEntities() {}
}
