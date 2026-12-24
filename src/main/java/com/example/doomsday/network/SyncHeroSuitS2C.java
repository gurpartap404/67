package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/**
 * Broadcasts which hero suit overlay a player currently has active so both local
 * and remote clients render the matching full-body superhero suit in multiplayer.
 */
public record SyncHeroSuitS2C(int entityId, Optional<Identifier> kit) implements CustomPacketPayload {
    public static final Type<SyncHeroSuitS2C> TYPE = new Type<>(DoomsdayHeroes.id("sync_hero_suit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncHeroSuitS2C> CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), SyncHeroSuitS2C::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBoolean(kit.isPresent());
        kit.ifPresent(id -> Identifier.STREAM_CODEC.encode(buf, id));
    }

    private static SyncHeroSuitS2C read(RegistryFriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        Optional<Identifier> kit = buf.readBoolean()
                ? Optional.of(Identifier.STREAM_CODEC.decode(buf))
                : Optional.empty();
        return new SyncHeroSuitS2C(entityId, kit);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
