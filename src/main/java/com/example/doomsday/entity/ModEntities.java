package com.example.doomsday.entity;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static EntityType<ThrownStormbreaker> THROWN_STORMBREAKER;

    public static void register() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(
                Registries.ENTITY_TYPE, DoomsdayHeroes.id("thrown_stormbreaker"));
        THROWN_STORMBREAKER = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<ThrownStormbreaker>of(ThrownStormbreaker::new, MobCategory.MISC)
                        .sized(0.6F, 0.6F)
                        .clientTrackingRange(6)
                        .updateInterval(2)
                        .build(key));
    }

    private ModEntities() {}
}
