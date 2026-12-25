package com.example.doomsday.world;

import com.example.doomsday.DoomsdayHeroes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Places reusable MC 1.21.11 .nbt structure templates from data/doomsdayheroes/structure/
 * into Neo-Tokyo using Minecraft's native StructureTemplateManager.
 * Guarded per-session so templates place cleanly once without lag or duplication.
 */
public final class NeoTokyoStructures {
    private static final Set<String> PLACED_DISTRICTS = new HashSet<>();

    private NeoTokyoStructures() {}

    public static void ensureDistrictProps(ServerLevel level) {
        String key = level.dimension().identifier().toString();
        if (!PLACED_DISTRICTS.add(key)) return;

        int gy = NeoTokyoChunkGenerator.GROUND_Y;
        RandomSource rng = level.getRandom();

        // Detailed open-front Shibuya ramen shops around the main crossing plazas
        placeTemplate(level, "shibuya_ramen_shop", new BlockPos(14, gy, -27), Rotation.NONE, rng);
        placeTemplate(level, "shibuya_ramen_shop", new BlockPos(-22, gy, -27), Rotation.NONE, rng);
        placeTemplate(level, "shibuya_ramen_shop", new BlockPos(14, gy, 21), Rotation.CLOCKWISE_180, rng);
        placeTemplate(level, "shibuya_ramen_shop", new BlockPos(-22, gy, 21), Rotation.CLOCKWISE_180, rng);

        // Glowing Japanese vending machines + covered benches + cherry planters
        placeTemplate(level, "vending_kiosk", new BlockPos(14, gy, -16), Rotation.NONE, rng);
        placeTemplate(level, "vending_kiosk", new BlockPos(-20, gy, -16), Rotation.NONE, rng);
        placeTemplate(level, "vending_kiosk", new BlockPos(14, gy, 15), Rotation.CLOCKWISE_180, rng);
        placeTemplate(level, "vending_kiosk", new BlockPos(-20, gy, 15), Rotation.CLOCKWISE_180, rng);

        // Authentic curved Kyoto Torii gates framing the shrine approach path
        placeTemplate(level, "kyoto_torii_gate", new BlockPos(NeoTokyoChunkGenerator.KYOTO_X - 7, gy + 1, -66), Rotation.NONE, rng);
        placeTemplate(level, "kyoto_torii_gate", new BlockPos(NeoTokyoChunkGenerator.KYOTO_X - 7, gy + 1, -86), Rotation.NONE, rng);
        placeTemplate(level, "kyoto_torii_gate", new BlockPos(NeoTokyoChunkGenerator.KYOTO_X - 7, gy + 1, -106), Rotation.NONE, rng);
        placeTemplate(level, "kyoto_torii_gate", new BlockPos(NeoTokyoChunkGenerator.KYOTO_X - 7, gy + 1, -122), Rotation.NONE, rng);

        // Detailed rooftop AC/water-tower/antenna props on central Shibuya podium rooftops
        placeTemplate(level, "rooftop_props", new BlockPos(36, 126, 36), Rotation.NONE, rng);
        placeTemplate(level, "rooftop_props", new BlockPos(-44, 126, 36), Rotation.CLOCKWISE_90, rng);
    }

    public static boolean placeTemplate(ServerLevel level, String name, BlockPos origin,
                                        Rotation rotation, RandomSource rng) {
        try {
            level.getChunk(origin.getX() >> 4, origin.getZ() >> 4);
            Optional<StructureTemplate> opt = level.getStructureManager().get(DoomsdayHeroes.id(name));
            if (opt.isEmpty()) return false;
            StructurePlaceSettings settings = new StructurePlaceSettings()
                    .setRotation(rotation)
                    .setMirror(Mirror.NONE)
                    .setIgnoreEntities(true);
            return opt.get().placeInWorld(level, origin, origin, settings, rng, Block.UPDATE_CLIENTS);
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void resetSessionCache() {
        PLACED_DISTRICTS.clear();
    }
}
