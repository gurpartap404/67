package com.example.doomsday.power;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public interface Ability {
    Identifier id();
    int cooldownTicks();
    int energyCost();
    int instabilityGain();

    /** @param power damage multiplier. Return false if nothing happened (no cost is charged). */
    boolean activate(ServerPlayer player, float power);
}
