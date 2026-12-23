package com.example.doomsday.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.*;

/** Saved per player. Only the server changes it. */
public class PowerData {
    public static final int MAX = 100;

    public static final Codec<PowerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.optionalFieldOf("active").forGetter(d -> Optional.ofNullable(d.active)),
            Identifier.CODEC.listOf().fieldOf("unlocked").forGetter(d -> List.copyOf(d.unlocked)),
            Codec.INT.fieldOf("energy").forGetter(d -> d.energy),
            Codec.INT.fieldOf("instability").forGetter(d -> d.instability),
            Codec.unboundedMap(Identifier.CODEC, Codec.INT).fieldOf("cooldowns").forGetter(d -> d.cooldowns)
    ).apply(i, (active, unlocked, energy, instability, cooldowns) -> {
        PowerData d = new PowerData();
        d.active = active.orElse(null);
        d.unlocked.addAll(unlocked);
        d.energy = energy;
        d.instability = instability;
        d.cooldowns.putAll(cooldowns);
        return d;
    }));

    public Identifier active;
    public final Set<Identifier> unlocked = new LinkedHashSet<>();
    public int energy = MAX;
    public int instability = 0;
    public final Map<Identifier, Integer> cooldowns = new HashMap<>();
}
