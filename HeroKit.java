package com.example.doomsday.power;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

public interface HeroKit {
    Identifier id();

    /** May return null if the slot is empty. */
    Ability ability(AbilitySlot slot);

    default void onEquip(ServerPlayer player) {}
    default void onRemove(ServerPlayer player) {}
    default void tick(ServerPlayer player) {}
    default boolean allowDamage(ServerPlayer player, DamageSource source, float amount) { return true; }
    default void afterDamage(ServerPlayer player, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {}
}
