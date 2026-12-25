package com.example.doomsday.network;

import com.example.doomsday.DoomsdayHeroes;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Lightweight S2C trigger packet instructing nearby clients to spawn a procedural 3D VFX
 * effect (and optional decaying camera screen shake).
 */
public record SpawnVfxS2C(
        byte vfxId,
        double x1, double y1, double z1,
        double x2, double y2, double z2,
        float radius,
        int colorArgb,
        int durationTicks,
        float shakeIntensity,
        int entityId
) implements CustomPacketPayload {
    public static final Type<SpawnVfxS2C> TYPE = new Type<>(DoomsdayHeroes.id("spawn_vfx"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpawnVfxS2C> CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), SpawnVfxS2C::read);

    public static final double DEFAULT_BROADCAST_RANGE = 96.0;

    public VfxType vfxType() {
        return VfxType.byId(vfxId & 0xFF);
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeByte(vfxId);
        buf.writeDouble(x1);
        buf.writeDouble(y1);
        buf.writeDouble(z1);
        buf.writeDouble(x2);
        buf.writeDouble(y2);
        buf.writeDouble(z2);
        buf.writeFloat(radius);
        buf.writeInt(colorArgb);
        buf.writeVarInt(durationTicks);
        buf.writeFloat(shakeIntensity);
        buf.writeVarInt(entityId);
    }

    private static SpawnVfxS2C read(RegistryFriendlyByteBuf buf) {
        byte vfxId = buf.readByte();
        double x1 = buf.readDouble();
        double y1 = buf.readDouble();
        double z1 = buf.readDouble();
        double x2 = buf.readDouble();
        double y2 = buf.readDouble();
        double z2 = buf.readDouble();
        float radius = buf.readFloat();
        int colorArgb = buf.readInt();
        int durationTicks = buf.readVarInt();
        float shakeIntensity = buf.readFloat();
        int entityId = buf.readVarInt();
        return new SpawnVfxS2C(vfxId, x1, y1, z1, x2, y2, z2, radius, colorArgb, durationTicks, shakeIntensity, entityId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void broadcast(ServerLevel level, VfxType type, Vec3 p1, Vec3 p2,
                                 float radius, int colorArgb, int durationTicks,
                                 float shakeIntensity, int entityId) {
        double maxDistSqr = DEFAULT_BROADCAST_RANGE * DEFAULT_BROADCAST_RANGE;
        SpawnVfxS2C packet = new SpawnVfxS2C(
                (byte) type.ordinal(),
                p1.x, p1.y, p1.z,
                p2.x, p2.y, p2.z,
                radius,
                colorArgb,
                Math.max(1, durationTicks),
                shakeIntensity,
                entityId
        );
        for (ServerPlayer player : level.players()) {
            if (player.isRemoved() || !ServerPlayNetworking.canSend(player, SpawnVfxS2C.TYPE)) continue;
            if (player.position().distanceToSqr(p1) <= maxDistSqr
                    || player.position().distanceToSqr(p2) <= maxDistSqr) {
                ServerPlayNetworking.send(player, packet);
            }
        }
    }

    public static void broadcastPoint(ServerLevel level, VfxType type, Vec3 pos,
                                      float radius, int colorArgb, int durationTicks, float shakeIntensity) {
        broadcast(level, type, pos, pos, radius, colorArgb, durationTicks, shakeIntensity, -1);
    }

    public static void broadcastEntity(ServerLevel level, VfxType type, ServerPlayer player,
                                       float radius, int colorArgb, int durationTicks, float shakeIntensity) {
        Vec3 pos = player.position();
        broadcast(level, type, pos, pos, radius, colorArgb, durationTicks, shakeIntensity, player.getId());
    }
}
