package com.example.doomsday.world;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Helper for entering/leaving the Orbital Citadel dimension (doomsdayheroes:orbital_citadel).
 */
public final class OrbitalCitadelDimension {
    public static final ResourceKey<Level> DIMENSION_KEY = ResourceKey.create(
            Registries.DIMENSION, DoomsdayHeroes.id("orbital_citadel"));

    // Safe well-lit Shibuya sidewalk/plaza overlooking the diagonal Scramble Crossing & neon skyline
    public static final Vec3 ARRIVAL_POS = new Vec3(0.5, NeoTokyoChunkGenerator.GROUND_Y + 1.0, 14.5);

    private OrbitalCitadelDimension() {}

    public static boolean teleportToCitadel(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) return false;
        ServerLevel target = server.getLevel(DIMENSION_KEY);
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.citadel_missing"), true);
            return false;
        }
        // Force Shibuya Crossing chunks to load so solid y=64 ground & .nbt street props exist immediately
        target.getChunk(0, 0);
        target.getChunk(-1, 0);
        target.getChunk(0, 1);
        target.getChunk(-1, -1);
        NeoTokyoStructures.ensureDistrictProps(target);

        int safeY = WorldEventManager.findSolidGroundY(target, 0, 14);
        if (safeY < 0) safeY = NeoTokyoChunkGenerator.GROUND_Y + 1;
        Vec3 dest = new Vec3(ARRIVAL_POS.x, safeY, ARRIVAL_POS.z);
        player.teleport(new TeleportTransition(
                target, dest, Vec3.ZERO, 180.0F, -6.0F, TeleportTransition.DO_NOTHING));
        player.resetFallDistance();

        // Populate living civilians along Shibuya & Kyoto immediately + grant safe arrival grace period
        WorldEventManager.grantArrivalGrace(player, 400);
        WorldEventManager.ensureLivingCivilians(target, dest, true);

        target.playSound(null, dest.x, dest.y, dest.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.15F);
        player.displayClientMessage(Component.translatable("message.doomsdayheroes.citadel_enter"), true);
        return true;
    }

    public static boolean teleportToOverworld(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) return false;
        ServerLevel overworld = server.overworld();
        BlockPos spawn = overworld.getLevelData().getRespawnData().pos();
        int topY = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
        Vec3 dest = new Vec3(spawn.getX() + 0.5, Math.max(spawn.getY(), topY) + 1.0, spawn.getZ() + 0.5);
        player.teleport(new TeleportTransition(
                overworld, dest, Vec3.ZERO, player.getYRot(), player.getXRot(), TeleportTransition.DO_NOTHING));
        player.resetFallDistance();
        overworld.playSound(null, dest.x, dest.y, dest.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.9F);
        player.displayClientMessage(Component.translatable("message.doomsdayheroes.citadel_leave"), true);
        return true;
    }
}
