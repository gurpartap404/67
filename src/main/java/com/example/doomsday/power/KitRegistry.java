package com.example.doomsday.power;

import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public final class KitRegistry {
    private static final Map<Identifier, HeroKit> KITS = new HashMap<>();

    public static void register(HeroKit kit) {
        if (KITS.put(kit.id(), kit) != null) {
            throw new IllegalStateException("Duplicate kit: " + kit.id());
        }
    }

    public static HeroKit get(Identifier id) {
        return id == null ? null : KITS.get(id);
    }
}
