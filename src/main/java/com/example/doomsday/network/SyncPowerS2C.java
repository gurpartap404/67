package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.power.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.*;

public record SyncPowerS2C(Optional<Identifier> active, List<Identifier> unlocked, int energy,
                           int instability, int primaryCooldown, int secondaryCooldown,
                           int tertiaryCooldown, int quaternaryCooldown)
        implements CustomPacketPayload {
    public static final Type<SyncPowerS2C> TYPE = new Type<>(DoomsdayHeroes.id("sync_power"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPowerS2C> CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), SyncPowerS2C::read);

    public static SyncPowerS2C of(PowerData d) {
        HeroKit kit = KitRegistry.get(d.active);
        return new SyncPowerS2C(
                Optional.ofNullable(d.active),
                List.copyOf(d.unlocked),
                d.energy,
                d.instability,
                cooldown(d, kit, AbilitySlot.PRIMARY),
                cooldown(d, kit, AbilitySlot.SECONDARY),
                cooldown(d, kit, AbilitySlot.TERTIARY),
                cooldown(d, kit, AbilitySlot.QUATERNARY));
    }

    private static int cooldown(PowerData d, HeroKit kit, AbilitySlot slot) {
        Ability a = kit == null ? null : kit.ability(slot);
        return a == null ? 0 : d.cooldowns.getOrDefault(a.id(), 0);
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(active.isPresent());
        active.ifPresent(id -> Identifier.STREAM_CODEC.encode(buf, id));
        buf.writeVarInt(unlocked.size());
        unlocked.forEach(id -> Identifier.STREAM_CODEC.encode(buf, id));
        buf.writeVarInt(energy);
        buf.writeVarInt(instability);
        buf.writeVarInt(primaryCooldown);
        buf.writeVarInt(secondaryCooldown);
        buf.writeVarInt(tertiaryCooldown);
        buf.writeVarInt(quaternaryCooldown);
    }

    private static SyncPowerS2C read(RegistryFriendlyByteBuf buf) {
        Optional<Identifier> active = buf.readBoolean()
                ? Optional.of(Identifier.STREAM_CODEC.decode(buf)) : Optional.empty();
        int size = buf.readVarInt();
        List<Identifier> unlocked = new ArrayList<>();
        for (int i = 0; i < size; i++) unlocked.add(Identifier.STREAM_CODEC.decode(buf));
        return new SyncPowerS2C(
                active,
                unlocked,
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
