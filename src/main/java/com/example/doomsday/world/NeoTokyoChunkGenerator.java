package com.example.doomsday.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Deterministic, architecturally detailed ChunkGenerator for the solid Neo-Tokyo / Japan megacity.
 *
 * Eliminates plain cuboid boxes using layered modern Japanese & cyberpunk building palettes:
 *   - Solid bedrock-to-street foundation across (-256..256, extended apron ±304), zero void gaps
 *   - Shibuya Scramble Crossing (0, 64, 0): diagonal + zebra crosswalks, Japanese streetlamps,
 *     red/blue glowing vending machines, benches, cherry planters, & overhead steel cables
 *   - Stepped Setback Skyscrapers: wide commercial podiums with striped wool awnings & warm froglights,
 *     outer dark deepslate structural ribs, 1-block RECESSED stained-glass curtain walls,
 *     protruding horizontal spandrel ledges, vertical neon blade signs with froglights/end rods,
 *     external fire-escape iron railings, and detailed rooftops (AC units, water towers, antennas, helipads)
 *   - Kyoto Temple & Shrine Quarter (-118, 64, -108): curved upturned vermilion Torii gates,
 *     cherry blossom courtyard, koi pond with arched bridge, & 5-tier curved bellcast Pagoda
 *   - Tokyo Tower / Skytree Spire (128, 64, -118): soaring red-and-white lattice tower to y=232
 *   - Citadel Overlook Plaza (0, 64, 128): circular showdown arena beneath a glowing neon halo ring
 */
public class NeoTokyoChunkGenerator extends ChunkGenerator {
    public static final MapCodec<NeoTokyoChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
            ).apply(instance, NeoTokyoChunkGenerator::new));

    public static final int MIN_Y = -64;
    public static final int GEN_DEPTH = 384; // max Y = 319
    public static final int FOUNDATION_BOTTOM_Y = 55;
    public static final int GROUND_Y = 64;
    public static final int CITY_HALF = 256;
    public static final int APRON_HALF = 304;

    // Hardcoded district landmarks shared by OrbitalCitadelDimension, MissionManager, & WorldEventManager
    public static final int SHIBUYA_X = 0, SHIBUYA_Z = 0;
    public static final int KYOTO_X = -118, KYOTO_Z = -108;
    public static final int PAGODA_X = -118, PAGODA_Z = -142;
    public static final int TOWER_X = 128, TOWER_Z = -118;
    public static final int OVERLOOK_X = 0, OVERLOOK_Z = 128;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
    private static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState POLISHED_DEEPSLATE = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState DEEPSLATE_BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState DEEPSLATE_TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState POLISHED_BASALT = Blocks.POLISHED_BASALT.defaultBlockState();
    private static final BlockState BLACK_CONCRETE = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState GRAY_CONCRETE = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final BlockState LIGHT_GRAY_CONCRETE = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState WHITE_CONCRETE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState CALCITE = Blocks.CALCITE.defaultBlockState();
    private static final BlockState RED_CONCRETE = Blocks.RED_CONCRETE.defaultBlockState();
    private static final BlockState CYAN_CONCRETE = Blocks.CYAN_CONCRETE.defaultBlockState();
    private static final BlockState MAGENTA_CONCRETE = Blocks.MAGENTA_CONCRETE.defaultBlockState();
    private static final BlockState PINK_CONCRETE = Blocks.PINK_CONCRETE.defaultBlockState();
    private static final BlockState YELLOW_CONCRETE = Blocks.YELLOW_CONCRETE.defaultBlockState();
    private static final BlockState LIME_CONCRETE = Blocks.LIME_CONCRETE.defaultBlockState();
    private static final BlockState BLUE_CONCRETE = Blocks.BLUE_CONCRETE.defaultBlockState();
    private static final BlockState RED_WOOL = Blocks.RED_WOOL.defaultBlockState();
    private static final BlockState WHITE_WOOL = Blocks.WHITE_WOOL.defaultBlockState();
    private static final BlockState CYAN_WOOL = Blocks.CYAN_WOOL.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    private static final BlockState STONE_BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState SAND = Blocks.SAND.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    private static final BlockState TINTED_GLASS = Blocks.TINTED_GLASS.defaultBlockState();
    private static final BlockState LIGHT_BLUE_GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    private static final BlockState CYAN_GLASS = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
    private static final BlockState RED_GLASS = Blocks.RED_STAINED_GLASS.defaultBlockState();
    private static final BlockState IRON = Blocks.IRON_BLOCK.defaultBlockState();
    private static final BlockState IRON_BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState IRON_TRAPDOOR = Blocks.IRON_TRAPDOOR.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState SEA_LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState OCHRE_FROGLIGHT = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    private static final BlockState PEARLESCENT_FROGLIGHT = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
    private static final BlockState VERDANT_FROGLIGHT = Blocks.VERDANT_FROGLIGHT.defaultBlockState();
    private static final BlockState SHROOMLIGHT = Blocks.SHROOMLIGHT.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState OAK_PLANKS = Blocks.OAK_PLANKS.defaultBlockState();
    private static final BlockState DARK_OAK_PLANKS = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState DARK_OAK_FENCE = Blocks.DARK_OAK_FENCE.defaultBlockState();
    private static final BlockState DARK_OAK_SLAB = Blocks.DARK_OAK_SLAB.defaultBlockState();
    private static final BlockState SPRUCE_PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState BLACKSTONE_BRICKS = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState BLACKSTONE_SLAB = Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState();
    private static final BlockState DEEPSLATE_TILE_SLAB = Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
    private static final BlockState CHERRY_LOG = Blocks.CHERRY_LOG.defaultBlockState();
    private static final BlockState CHERRY_LEAVES = Blocks.CHERRY_LEAVES.defaultBlockState();
    private static final BlockState END_ROD = Blocks.END_ROD.defaultBlockState();
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState SOUL_LANTERN = Blocks.SOUL_LANTERN.defaultBlockState();

    private static final int[][] CHERRY_TREES = {
            {-72, -62}, {-88, -80}, {-66, -112}, {-148, -124}, {-92, -138},
            {-158, -148}, {-84, -158}, {-162, -68}, {-104, -64}, {-136, -162}
    };

    private static final int[] TORII_Z = {-64, -84, -104, -120};

    public NeoTokyoChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk) {
        // Solid city world — no cave carvers.
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random, ChunkAccess chunk) {
        // Built deterministically inside fillFromNoise.
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
        // Living civilians are managed cleanly by WorldEventManager.
    }

    @Override
    public int getGenDepth() { return GEN_DEPTH; }

    @Override
    public int getSeaLevel() { return GROUND_Y - 2; }

    @Override
    public int getMinY() { return MIN_Y; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
                                                        StructureManager structureManager, ChunkAccess chunk) {
        int startX = chunk.getPos().getMinBlockX();
        int startZ = chunk.getPos().getMinBlockZ();
        int endX = startX + 15;
        int endZ = startZ + 15;

        if (Math.min(Math.abs(startX), Math.abs(endX)) > APRON_HALF
                && Math.min(Math.abs(startZ), Math.abs(endZ)) > APRON_HALF) {
            return CompletableFuture.completedFuture(chunk);
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = startX; x <= endX; x++) {
            for (int z = startZ; z <= endZ; z++) {
                boolean insideCity = Math.abs(x) <= CITY_HALF && Math.abs(z) <= CITY_HALF;
                boolean insideApron = Math.abs(x) <= APRON_HALF && Math.abs(z) <= APRON_HALF;
                if (!insideApron) continue;

                // 1. Solid continuous bedrock-to-street foundation (ZERO void anywhere in city!)
                buildSolidFoundation(chunk, pos, x, z, insideCity);
                if (!insideCity) continue;

                boolean inKyoto = (x >= -184 && x <= -48 && z >= -184 && z <= -48);
                boolean inTowerYard = Math.hypot(x - TOWER_X, z - TOWER_Z) <= 36.0;
                boolean inOverlook = Math.hypot(x - OVERLOOK_X, z - OVERLOOK_Z) <= 30.0;

                // 2. Ground layer (y=64) with Scramble crosswalks, curbed sidewalks, & lush Kyoto park
                if (inKyoto) {
                    buildKyotoGround(chunk, pos, x, z);
                } else if (inOverlook) {
                    buildOverlookGround(chunk, pos, x, z);
                } else if (inTowerYard) {
                    buildTowerGround(chunk, pos, x, z);
                } else {
                    buildShibuyaGround(chunk, pos, x, z);
                }

                // 3. Eye-level street life: Japanese streetlamps, traffic lights, planters, & overhead cables
                if (!inKyoto && !inTowerYard && !inOverlook) {
                    buildTrafficLightsAndLamps(chunk, pos, x, z);
                    buildOverheadCables(chunk, pos, x, z);
                }

                // 4. Kyoto curved Torii gates, cherry blossoms, koi bridge, & 5-tier curved Pagoda
                if (inKyoto) {
                    for (int tz : TORII_Z) {
                        buildCurvedToriiColumn(chunk, pos, x, z, KYOTO_X, tz);
                    }
                    for (int[] tr : CHERRY_TREES) {
                        buildCherryTreeColumn(chunk, pos, x, z, tr[0], tr[1]);
                    }
                    buildCurvedPagodaColumn(chunk, pos, x, z);
                    buildKoiBridgeColumn(chunk, pos, x, z);
                }

                // 5. Tokyo Tower / Skytree red-and-white lattice spire (y=64..232)
                if (inTowerYard) {
                    buildTokyoTowerColumn(chunk, pos, x, z);
                }

                // 6. Detailed Stepped Skyscrapers (NO flat cuboids!)
                if (!inKyoto && !inTowerYard && !inOverlook) {
                    buildDetailedSkyscraperColumn(chunk, pos, x, z);
                }

                // 7. Dramatic glowing neon halo ring overhead above Citadel Overlook
                double ringDist = Math.hypot(x - OVERLOOK_X, z - OVERLOOK_Z);
                if (ringDist >= 24.0 && ringDist <= 31.0) {
                    buildHaloRingColumn(chunk, pos, x, z, ringDist);
                }

                // 8. Illuminated perimeter seawall at ±256
                if (Math.abs(x) == CITY_HALF || Math.abs(z) == CITY_HALF) {
                    BlockState wall = (Math.floorMod(x + z, 8) == 0) ? SEA_LANTERN : POLISHED_DEEPSLATE;
                    setBlock(chunk, pos, x, GROUND_Y + 1, z, wall);
                }
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    private void buildSolidFoundation(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, boolean insideCity) {
        setBlock(chunk, pos, x, FOUNDATION_BOTTOM_Y, z, BEDROCK);
        for (int y = FOUNDATION_BOTTOM_Y + 1; y <= GROUND_Y - 2; y++) {
            setBlock(chunk, pos, x, y, z, y < 60 ? DEEPSLATE : STONE);
        }
        setBlock(chunk, pos, x, GROUND_Y - 1, z, insideCity ? POLISHED_DEEPSLATE : STONE);
        if (!insideCity) {
            setBlock(chunk, pos, x, GROUND_Y, z, ((x + z) & 7) == 0 ? MOSS : GRASS);
        }
    }

    private void buildShibuyaGround(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        boolean mainRoadX = az <= 10;
        boolean mainRoadZ = ax <= 10;

        int gx = Math.floorMod(x + 20, 40);
        int gz = Math.floorMod(z + 20, 40);
        boolean gridRoad = (gx <= 5 || gx >= 35 || gz <= 5 || gz >= 35);

        // Central Shibuya Scramble Crossing with iconic diagonal zebra stripes!
        if (mainRoadX && mainRoadZ) {
            boolean diag1 = Math.abs(x - z) <= 1 && Math.floorMod(x + z, 3) != 0 && ax >= 2;
            boolean diag2 = Math.abs(x + z) <= 1 && Math.floorMod(x - z, 3) != 0 && ax >= 2;
            if (ax == 0 && az == 0) {
                setBlock(chunk, pos, x, GROUND_Y, z, SEA_LANTERN);
            } else if (diag1 || diag2) {
                setBlock(chunk, pos, x, GROUND_Y, z, WHITE_CONCRETE);
            } else {
                setBlock(chunk, pos, x, GROUND_Y, z, BLACK_CONCRETE);
            }
            return;
        }

        // Crisp zebra crosswalks bordering all 4 arms
        if (mainRoadZ && az >= 11 && az <= 19) {
            boolean stripe = Math.floorMod(x, 3) != 0 && ax <= 9;
            setBlock(chunk, pos, x, GROUND_Y, z, stripe ? WHITE_CONCRETE : BLACK_CONCRETE);
            return;
        }
        if (mainRoadX && ax >= 11 && ax <= 19) {
            boolean stripe = Math.floorMod(z, 3) != 0 && az <= 9;
            setBlock(chunk, pos, x, GROUND_Y, z, stripe ? WHITE_CONCRETE : BLACK_CONCRETE);
            return;
        }

        if (mainRoadX || mainRoadZ) {
            boolean laneLine = (mainRoadX && az == 0 && Math.floorMod(x, 6) < 3)
                    || (mainRoadZ && ax == 0 && Math.floorMod(z, 6) < 3);
            setBlock(chunk, pos, x, GROUND_Y, z, laneLine ? YELLOW_CONCRETE : BLACK_CONCRETE);
            return;
        }

        // Curbed neon-trimmed sidewalks bordering main boulevards
        if ((ax >= 11 && ax <= 14) || (az >= 11 && az <= 14)) {
            boolean curbEdge = (ax == 11 || az == 11);
            boolean accent = curbEdge && Math.floorMod(x + z, 8) == 0;
            setBlock(chunk, pos, x, GROUND_Y, z, accent ? SEA_LANTERN : (curbEdge ? GRAY_CONCRETE : LIGHT_GRAY_CONCRETE));
            return;
        }

        if (gridRoad) {
            boolean centerDash = (gx == 0 && Math.floorMod(z, 6) < 3) || (gz == 0 && Math.floorMod(x, 6) < 3);
            setBlock(chunk, pos, x, GROUND_Y, z, centerDash ? WHITE_CONCRETE : GRAY_CONCRETE);
        } else {
            // Subtle sidewalk paving pattern around towers
            int pat = Math.floorMod(x, 4) + Math.floorMod(z, 4);
            setBlock(chunk, pos, x, GROUND_Y, z, pat == 0 ? POLISHED_BASALT : ((x + z) & 1) == 0 ? DEEPSLATE_TILE : POLISHED_DEEPSLATE);
        }
    }

    private void buildTrafficLightsAndLamps(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        // 4 iconic Shibuya corner traffic signal gantries
        int[][] poles = {{12, 12}, {-12, 12}, {12, -12}, {-12, -12}};
        for (int[] p : poles) {
            if (x == p[0] && z == p[1]) {
                for (int y = GROUND_Y + 1; y <= GROUND_Y + 7; y++) {
                    setBlock(chunk, pos, x, y, z, y == GROUND_Y + 1 ? POLISHED_DEEPSLATE : IRON_BARS);
                }
                setBlock(chunk, pos, x, GROUND_Y + 8, z, SEA_LANTERN);
            } else if (z == p[1] && Math.abs(x - p[0]) >= 1 && Math.abs(x - p[0]) <= 4 && Math.abs(x) < Math.abs(p[0])) {
                setBlock(chunk, pos, x, GROUND_Y + 6, z, BLACK_CONCRETE);
                int d = Math.abs(x - p[0]);
                if (d == 2) setBlock(chunk, pos, x, GROUND_Y + 5, z, RED_CONCRETE);
                if (d == 3) setBlock(chunk, pos, x, GROUND_Y + 5, z, YELLOW_CONCRETE);
                if (d == 4) setBlock(chunk, pos, x, GROUND_Y + 5, z, LIME_CONCRETE);
            }
        }

        // Japanese arched streetlamps lining the main boulevards every 24 blocks
        int ax = Math.abs(x);
        int az = Math.abs(z);
        if ((ax == 12 && az >= 28 && az % 24 == 4) || (az == 12 && ax >= 28 && ax % 24 == 4)) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, POLISHED_DEEPSLATE);
            for (int y = GROUND_Y + 2; y <= GROUND_Y + 6; y++) {
                setBlock(chunk, pos, x, y, z, IRON_BARS);
            }
            setBlock(chunk, pos, x, GROUND_Y + 7, z, BLACK_CONCRETE);
        }
        if ((ax == 11 && az >= 28 && az % 24 == 4) || (az == 11 && ax >= 28 && ax % 24 == 4)) {
            setBlock(chunk, pos, x, GROUND_Y + 7, z, BLACK_CONCRETE);
            setBlock(chunk, pos, x, GROUND_Y + 6, z, OCHRE_FROGLIGHT);
        }

        // Street-level potted cherry planters & glowing vending machines along outer sidewalks
        if ((ax == 13 && az >= 36 && az % 24 == 12) || (az == 13 && ax >= 36 && ax % 24 == 12)) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, MOSS);
            setBlock(chunk, pos, x, GROUND_Y + 2, z, CHERRY_LEAVES);
            setBlock(chunk, pos, x, GROUND_Y + 3, z, LANTERN);
        }
        if (ax == 13 && az >= 44 && az % 32 == 12) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, (x > 0) ? RED_CONCRETE : BLUE_CONCRETE);
            setBlock(chunk, pos, x, GROUND_Y + 2, z, (x > 0) ? SHROOMLIGHT : SEA_LANTERN);
            setBlock(chunk, pos, x, GROUND_Y + 3, z, IRON_TRAPDOOR);
        }
    }

    private void buildOverheadCables(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        // Subtle steel power/neon cable spans strung across side streets between blocks
        int gz = Math.floorMod(z + 20, 40);
        int gx = Math.floorMod(x + 20, 40);
        if (Math.abs(x) > 22 && Math.abs(z) > 22 && (gx == 18 || gx == 22) && gz <= 6) {
            int sag = (gz == 3) ? 0 : 1;
            setBlock(chunk, pos, x, GROUND_Y + 10 + sag, z, (gz == 3 && gx == 18) ? LANTERN : IRON_BARS);
        }
    }

    private void buildKyotoGround(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        if (x == -184 || x == -48 || z == -184 || z == -48) {
            setBlock(chunk, pos, x, GROUND_Y, z, STONE_BRICKS);
            if (Math.abs(x) % 12 == 0 || Math.abs(z) % 12 == 0) {
                setBlock(chunk, pos, x, GROUND_Y + 1, z, STONE_BRICKS);
                setBlock(chunk, pos, x, GROUND_Y + 2, z, SHROOMLIGHT);
                setBlock(chunk, pos, x, GROUND_Y + 3, z, BLACKSTONE_SLAB);
            }
            return;
        }
        // Koi pond with solid basin
        if (x >= -160 && x <= -126 && z >= -98 && z <= -70) {
            setBlock(chunk, pos, x, GROUND_Y - 2, z, STONE_BRICKS);
            setBlock(chunk, pos, x, GROUND_Y - 1, z, ((x + z) % 11 == 0) ? SEA_LANTERN : SAND);
            setBlock(chunk, pos, x, GROUND_Y, z, WATER);
            return;
        }
        boolean mainPath = Math.abs(x - KYOTO_X) <= 3 && z >= -142 && z <= -48;
        boolean eastPath = Math.abs(z - (-62)) <= 2 && x >= KYOTO_X && x <= -48;
        if (mainPath || eastPath) {
            setBlock(chunk, pos, x, GROUND_Y, z, ((x + z) & 1) == 0 ? STONE_BRICKS : GRAVEL);
            if (mainPath && Math.abs(x - KYOTO_X) == 3 && Math.floorMod(z, 12) == 0) {
                setBlock(chunk, pos, x, GROUND_Y + 1, z, STONE_BRICKS);
                setBlock(chunk, pos, x, GROUND_Y + 2, z, OCHRE_FROGLIGHT);
                setBlock(chunk, pos, x, GROUND_Y + 3, z, BLACKSTONE_SLAB);
            }
            return;
        }
        setBlock(chunk, pos, x, GROUND_Y, z, ((hash(x, z) & 3) == 0) ? MOSS : GRASS);
    }

    private void buildCurvedToriiColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos,
                                        int x, int z, int cx, int cz) {
        if (Math.abs(z - cz) > 1) return;
        int dx = Math.abs(x - cx);
        if (dx > 7) return;
        if (dx == 4 && z == cz) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, BLACKSTONE_BRICKS);
            for (int y = GROUND_Y + 2; y <= GROUND_Y + 8; y++) {
                setBlock(chunk, pos, x, y, z, RED_CONCRETE);
            }
        }
        if (dx <= 6 && z == cz) setBlock(chunk, pos, x, GROUND_Y + 7, z, RED_CONCRETE);
        if (dx == 7 && z == cz) setBlock(chunk, pos, x, GROUND_Y + 7, z, BLACK_CONCRETE);
        if (dx <= 7) {
            if (z == cz) setBlock(chunk, pos, x, GROUND_Y + 9, z, RED_CONCRETE);
            setBlock(chunk, pos, x, GROUND_Y + 10, z, dx == 7 ? BLACKSTONE_SLAB : BLACK_CONCRETE);
            if (dx == 7 && z == cz) setBlock(chunk, pos, x, GROUND_Y + 11, z, BLACKSTONE_SLAB);
            if (dx == 0 && z == cz) setBlock(chunk, pos, x, GROUND_Y + 8, z, GOLD);
            if (dx == 3 && z == cz) setBlock(chunk, pos, x, GROUND_Y + 6, z, LANTERN);
        }
    }

    private void buildCherryTreeColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos,
                                       int x, int z, int tx, int tz) {
        int dx = x - tx;
        int dz = z - tz;
        int dSq = dx * dx + dz * dz;
        if (dSq > 16) return;
        if (dx == 0 && dz == 0) {
            for (int y = GROUND_Y + 1; y <= GROUND_Y + 6; y++) {
                setBlock(chunk, pos, x, y, z, CHERRY_LOG);
            }
        }
        if (dSq <= 12) {
            setBlock(chunk, pos, x, GROUND_Y + 5, z, CHERRY_LEAVES);
            setBlock(chunk, pos, x, GROUND_Y + 6, z, CHERRY_LEAVES);
        }
        if (dSq <= 6) setBlock(chunk, pos, x, GROUND_Y + 7, z, CHERRY_LEAVES);
        if (dSq <= 2) setBlock(chunk, pos, x, GROUND_Y + 8, z, CHERRY_LEAVES);
    }

    private void buildKoiBridgeColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        if (x < -160 || x > -126 || Math.abs(z - (-84)) > 2) return;
        double t = (x - (-143.0)) / 17.0;
        int archY = GROUND_Y + 1 + (int) Math.round(Math.max(0.0, 1.0 - t * t) * 2.2);
        setBlock(chunk, pos, x, archY, z, OAK_PLANKS);
        if (Math.abs(z - (-84)) == 2) {
            setBlock(chunk, pos, x, archY + 1, z, RED_CONCRETE);
            if (Math.floorMod(x, 6) == 0) setBlock(chunk, pos, x, archY + 2, z, OCHRE_FROGLIGHT);
        }
    }

    private void buildCurvedPagodaColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        int dx = Math.abs(x - PAGODA_X);
        int dz = Math.abs(z - PAGODA_Z);
        if (dx > 16 || dz > 16) return;

        if (dx <= 13 && dz <= 13) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, STONE_BRICKS);
            setBlock(chunk, pos, x, GROUND_Y + 2, z, POLISHED_DEEPSLATE);
        }
        for (int tier = 0; tier < 5; tier++) {
            int baseY = GROUND_Y + 3 + tier * 8;
            int wallR = 11 - tier * 2;
            int eaveR = wallR + 4;

            if (dx <= wallR && dz <= wallR) {
                boolean isCorner = (dx == wallR && dz == wallR);
                boolean isWall = (dx == wallR || dz == wallR);
                boolean southDoor = (tier == 0 && z == PAGODA_Z + wallR && dx <= 2);

                for (int dy = 0; dy <= 5; dy++) {
                    int y = baseY + dy;
                    if (dy == 0) {
                        setBlock(chunk, pos, x, y, z, DARK_OAK_PLANKS);
                    } else if (isWall && !(southDoor && dy <= 4)) {
                        if (isCorner || dy == 5 || (dx % 4 == 0 && dz == wallR) || (dz % 4 == 0 && dx == wallR)) {
                            setBlock(chunk, pos, x, y, z, RED_CONCRETE);
                        } else if (dy == 2 || dy == 3) {
                            setBlock(chunk, pos, x, y, z, (dx == 0 || dz == 0) ? OCHRE_FROGLIGHT : CALCITE);
                        } else {
                            setBlock(chunk, pos, x, y, z, CALCITE);
                        }
                    } else if (dy == 5 && dx == 0 && dz == 0) {
                        setBlock(chunk, pos, x, y, z, SHROOMLIGHT);
                    } else {
                        setBlock(chunk, pos, x, y, z, AIR);
                    }
                }
            }
            // Curved upturned bellcast pagoda roof eaves
            if (dx <= eaveR && dz <= eaveR) {
                int roofY = baseY + 6;
                int edgeDist = Math.max(dx, dz) - wallR;
                if (edgeDist >= 3 && dx == eaveR && dz == eaveR) {
                    setBlock(chunk, pos, x, roofY + 1, z, BLACKSTONE_SLAB); // Upturned sweeping wing tip!
                    setBlock(chunk, pos, x, roofY, z, BLACKSTONE_BRICKS);
                } else if (edgeDist >= 2) {
                    setBlock(chunk, pos, x, roofY, z, (dx == eaveR || dz == eaveR) ? BLACKSTONE_SLAB : BLACKSTONE_BRICKS);
                } else if (edgeDist >= 0) {
                    setBlock(chunk, pos, x, roofY, z, BLACKSTONE_BRICKS);
                    setBlock(chunk, pos, x, roofY + 1, z, DEEPSLATE_TILE_SLAB);
                }
                if (dx == eaveR && dz == eaveR && tier <= 2) {
                    setBlock(chunk, pos, x, roofY - 1, z, LANTERN); // Eave hanging lantern!
                }
            }
        }
        if (dx == 0 && dz == 0) {
            for (int y = GROUND_Y + 43; y <= GROUND_Y + 54; y++) {
                setBlock(chunk, pos, x, y, z, y == GROUND_Y + 54 ? SEA_LANTERN : GOLD);
            }
        }
    }

    private void buildTowerGround(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        double d = Math.hypot(x - TOWER_X, z - TOWER_Z);
        if (d <= 22.0) {
            setBlock(chunk, pos, x, GROUND_Y, z, (Math.round(d) % 4 == 0) ? WHITE_CONCRETE : DEEPSLATE_TILE);
        } else {
            setBlock(chunk, pos, x, GROUND_Y, z, LIGHT_GRAY_CONCRETE);
        }
    }

    private void buildTokyoTowerColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        int dx = x - TOWER_X;
        int dz = z - TOWER_Z;
        int adx = Math.abs(dx);
        int adz = Math.abs(dz);
        if (adx > 26 || adz > 26) return;

        for (int y = GROUND_Y + 1; y <= 232; y++) {
            BlockState towerMat = (((y - GROUND_Y) / 18) % 2 == 0) ? RED_CONCRETE : WHITE_CONCRETE;
            if (y <= 118) {
                double t = (y - GROUND_Y) / 54.0;
                int legDist = (int) Math.round(18.0 * (1.0 - t * 0.58));
                boolean inLeg = (Math.abs(adx - legDist) <= 2 && Math.abs(adz - legDist) <= 2);
                boolean crossBrace = ((y % 12 == 0) && (adx == legDist && adz <= legDist || adz == legDist && adx <= legDist));
                if (inLeg || crossBrace) {
                    setBlock(chunk, pos, x, y, z, (y % 24 == 0 && inLeg) ? SEA_LANTERN : towerMat);
                }
            } else if (y <= 126) {
                if (adx <= 12 && adz <= 12) {
                    boolean shell = adx == 12 || adz == 12;
                    if (y == 118 || y == 126) {
                        setBlock(chunk, pos, x, y, z, shell ? SEA_LANTERN : QUARTZ);
                    } else if (shell) {
                        setBlock(chunk, pos, x, y, z, LIGHT_BLUE_GLASS);
                    } else {
                        setBlock(chunk, pos, x, y, z, AIR);
                    }
                }
            } else if (y <= 176) {
                double t = (y - 126.0) / 50.0;
                int r = (int) Math.round(7.5 * (1.0 - t * 0.45));
                boolean corner = Math.abs(adx - r) <= 1 && Math.abs(adz - r) <= 1;
                boolean ring = (y % 10 == 0) && (adx == r && adz <= r || adz == r && adx <= r);
                if (corner || ring) setBlock(chunk, pos, x, y, z, towerMat);
            } else if (y <= 184) {
                if (adx <= 7 && adz <= 7) {
                    boolean shell = adx == 7 || adz == 7;
                    if (y == 176 || y == 184) {
                        setBlock(chunk, pos, x, y, z, shell ? SEA_LANTERN : IRON);
                    } else if (shell) {
                        setBlock(chunk, pos, x, y, z, CYAN_GLASS);
                    } else {
                        setBlock(chunk, pos, x, y, z, AIR);
                    }
                }
            } else {
                if (adx == 0 && adz == 0) {
                    setBlock(chunk, pos, x, y, z, (y % 8 == 0 || y >= 230) ? SEA_LANTERN : WHITE_CONCRETE);
                } else if (y <= 200 && adx + adz == 1 && y % 4 == 0) {
                    setBlock(chunk, pos, x, y, z, RED_GLASS);
                }
            }
        }
    }

    private void buildOverlookGround(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        double d = Math.hypot(x - OVERLOOK_X, z - OVERLOOK_Z);
        if (d >= 26.5) {
            setBlock(chunk, pos, x, GROUND_Y, z, (Math.floorMod(x + z, 4) == 0) ? SEA_LANTERN : CYAN_CONCRETE);
        } else if (Math.abs(d - 16.0) <= 0.8 || d <= 2.5) {
            setBlock(chunk, pos, x, GROUND_Y, z, CYAN_GLASS);
            setBlock(chunk, pos, x, GROUND_Y - 1, z, SEA_LANTERN);
        } else {
            setBlock(chunk, pos, x, GROUND_Y, z, ((x + z) & 1) == 0 ? POLISHED_DEEPSLATE : DEEPSLATE_TILE);
        }
    }

    private void buildHaloRingColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, double dist) {
        int ringY = 198;
        for (int dy = 0; dy <= 4; dy++) {
            boolean outer = dist <= 25.0 || dist >= 30.0;
            if (dy == 0 || dy == 4) {
                setBlock(chunk, pos, x, ringY + dy, z, outer ? IRON : POLISHED_DEEPSLATE);
            } else if (outer) {
                setBlock(chunk, pos, x, ringY + dy, z, dy == 2 ? SEA_LANTERN : CYAN_GLASS);
            }
        }
    }

    /**
     * Architecturally sculpted Neo-Tokyo skyscrapers (zero flat cuboids!):
     *   - Commercial podium (y=65..76) with striped wool storefront awnings & warm lighting
     *   - Recessed mid-shaft glass curtain walls (inset 1 block behind dark outer structural ribs)
     *   - Stepped upper setback tier with parapet walls & glowing neon vertical blade signs
     *   - Detailed rooftops: AC units (iron trapdoor fans), water towers, stairwell bulkheads, helipads, antennas
     */
    private void buildDetailedSkyscraperColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        if (Math.abs(x) <= 15 || Math.abs(z) <= 15) return;

        int cellX = Math.floorDiv(x + 20, 40);
        int cellZ = Math.floorDiv(z + 20, 40);
        int gx = Math.floorMod(x + 20, 40);
        int gz = Math.floorMod(z + 20, 40);

        // Leave central Shibuya corner plazas clear for the .nbt ramen shops & vending kiosks
        if (Math.abs(x) <= 28 && Math.abs(z) <= 30) return;

        // Tower plot spans gx/gz in [7..33]
        if (gx < 7 || gx > 33 || gz < 7 || gz > 33) return;

        int h = hash(cellX, cellZ);
        int cx = 20, cz = 20;
        int d = Math.max(Math.abs(gx - cx), Math.abs(gz - cz));
        int totalH = 96 + Math.floorMod(h, 58);
        if (Math.abs(x) < 64 && Math.abs(z) < 64) totalH += 20;
        int podiumTop = GROUND_Y + 12;
        int setbackStart = podiumTop + (totalH - podiumTop) * 2 / 3;

        BlockState[] frames = {POLISHED_DEEPSLATE, DEEPSLATE_BRICKS, POLISHED_BASALT, GRAY_CONCRETE};
        BlockState[] windows = {LIGHT_BLUE_GLASS, CYAN_GLASS, TINTED_GLASS, GLASS};
        BlockState[] neonBlocks = {MAGENTA_CONCRETE, CYAN_CONCRETE, PINK_CONCRETE, YELLOW_CONCRETE, BLUE_CONCRETE, RED_CONCRETE};
        BlockState[] neonLights = {PEARLESCENT_FROGLIGHT, OCHRE_FROGLIGHT, VERDANT_FROGLIGHT, SEA_LANTERN};
        BlockState[] awningColors = {RED_WOOL, CYAN_WOOL, YELLOW_CONCRETE};

        BlockState frame = frames[Math.floorMod(h, frames.length)];
        BlockState window = windows[Math.floorMod(h >> 3, windows.length)];
        BlockState neon = neonBlocks[Math.floorMod(h >> 5, neonBlocks.length)];
        BlockState neonLight = neonLights[Math.floorMod(h >> 8, neonLights.length)];
        BlockState awning = awningColors[Math.floorMod(h >> 11, awningColors.length)];

        // Sidewalk-protruding vertical neon blade sign on one corner of the building
        boolean onBladeSign = (gx == 7 && gz == 13);
        if (onBladeSign) {
            for (int y = GROUND_Y + 8; y <= Math.min(totalH - 6, GROUND_Y + 42); y++) {
                boolean border = (y == GROUND_Y + 8 || y == GROUND_Y + 42);
                setBlock(chunk, pos, x, y, z, border ? BLACK_CONCRETE : (y % 4 == 0 ? neonLight : neon));
            }
            return;
        }
        // End-rod glowing frame beside the neon blade sign
        if (gx == 7 && gz == 14) {
            for (int y = GROUND_Y + 9; y <= Math.min(totalH - 7, GROUND_Y + 41); y += 2) {
                setBlock(chunk, pos, x, y, z, END_ROD);
            }
            return;
        }

        // Ground-floor striped storefront awnings projecting 1 block out (d == 13)
        if (d == 13) {
            boolean awningStrip = (Math.abs(gx - cx) <= 10 || Math.abs(gz - cz) <= 10);
            if (awningStrip) {
                setBlock(chunk, pos, x, GROUND_Y + 4, z, ((gx + gz) & 1) == 0 ? awning : WHITE_WOOL);
                if ((gx + gz) % 8 == 0) setBlock(chunk, pos, x, GROUND_Y + 3, z, LANTERN);
            }
            return;
        }

        for (int y = GROUND_Y + 1; y <= totalH; y++) {
            int relY = y - GROUND_Y;
            int outerR;
            if (y <= podiumTop) outerR = 12;
            else if (y <= setbackStart) outerR = 11;
            else outerR = 8; // Dramatic stepped upper setback crown!

            if (d > outerR) continue;

            boolean isRib = (d == outerR);
            boolean isGlassPlane = (d == outerR - 1);
            boolean isCorner = (Math.abs(gx - cx) == outerR && Math.abs(gz - cz) == outerR);
            boolean isColumn = isRib && ((gx - cx) % 4 == 0 || (gz - cz) % 4 == 0);
            boolean isSpandrel = (relY % 6 == 0) || y == podiumTop || y == setbackStart;
            boolean doorway = (y <= GROUND_Y + 4) && (Math.abs(gx - cx) <= 2 || Math.abs(gz - cz) <= 2);

            if (y == totalH) {
                // Rooftop slab + parapet + detailed props (AC, water tower, helipad, antenna)
                if (isRib) {
                    setBlock(chunk, pos, x, y, z, frame);
                    setBlock(chunk, pos, x, y + 1, z, isCorner ? RED_GLASS : IRON_BARS);
                } else {
                    boolean helipadRing = Math.abs(d - 5) == 0;
                    boolean helipadH = (Math.abs(gx - cx) == 2 && Math.abs(gz - cz) <= 2)
                            || (gz == cz && Math.abs(gx - cx) <= 2);
                    setBlock(chunk, pos, x, y, z,
                            helipadH ? WHITE_CONCRETE : (helipadRing ? YELLOW_CONCRETE : DEEPSLATE_TILE));
                }
                continue;
            }

            if (isRib) {
                if (doorway && (d >= 11)) {
                    setBlock(chunk, pos, x, y, z, AIR); // Walkable open lobby entrance!
                } else if (isCorner || isColumn || isSpandrel) {
                    setBlock(chunk, pos, x, y, z, (isSpandrel && y == podiumTop) ? neonLight : frame);
                } else if (y > podiumTop + 4 && y <= podiumTop + 14
                        && (Math.abs(gx - cx) <= 5 || Math.abs(gz - cz) <= 5)) {
                    // Wide horizontal glowing neon billboard screen mounted onto the podium overhang
                    setBlock(chunk, pos, x, y, z, (y % 3 == 0) ? neonLight : neon);
                } else if (y % 12 == 2 && outerR == 11 && gx == cx + outerR && Math.abs(gz - cz) <= 3) {
                    // External fire-escape iron balcony railing
                    setBlock(chunk, pos, x, y, z, IRON_BARS);
                }
                continue;
            }

            if (isGlassPlane) {
                if (doorway && y <= GROUND_Y + 4) {
                    setBlock(chunk, pos, x, y, z, AIR);
                } else if (relY <= 5) {
                    // Warm lit ground-floor shopfront interiors
                    setBlock(chunk, pos, x, y, z, (relY == 4 && (gx + gz) % 4 == 0) ? OCHRE_FROGLIGHT : GLASS);
                } else {
                    // 1-block recessed stained-glass curtain wall for crisp architectural depth!
                    boolean litRoom = (hash(gx / 2, y / 6 + cellX) & 3) == 0 && (relY % 6 == 3);
                    setBlock(chunk, pos, x, y, z, litRoom ? neonLight : window);
                }
                continue;
            }

            // Walkable hollow interior floors
            if (relY % 6 == 0) {
                setBlock(chunk, pos, x, y, z, (gx == cx && gz == cz) ? SEA_LANTERN : LIGHT_GRAY_CONCRETE);
            }
        }

        // Rooftop AC unit, water tower, & blinking spire antenna on top of every skyscraper
        int roofY = totalH + 1;
        if (gx >= cx - 5 && gx <= cx - 4 && gz >= cz - 5 && gz <= cz - 4) {
            setBlock(chunk, pos, x, roofY, z, LIGHT_GRAY_CONCRETE);
            setBlock(chunk, pos, x, roofY + 1, z, IRON_TRAPDOOR);
        }
        if (gx >= cx + 4 && gx <= cx + 6 && gz >= cz - 5 && gz <= cz - 3) {
            boolean leg = (gx == cx + 4 || gx == cx + 6) && (gz == cz - 5 || gz == cz - 3);
            if (leg) {
                setBlock(chunk, pos, x, roofY, z, IRON_BARS);
                setBlock(chunk, pos, x, roofY + 1, z, IRON_BARS);
            }
            setBlock(chunk, pos, x, roofY + 2, z, SPRUCE_PLANKS);
            setBlock(chunk, pos, x, roofY + 3, z, SPRUCE_PLANKS);
            setBlock(chunk, pos, x, roofY + 4, z, DARK_OAK_SLAB);
        }
        if (gx == cx && gz == cz && Math.floorMod(h, 2) == 0) {
            for (int i = 0; i < 8; i++) {
                setBlock(chunk, pos, x, roofY + i, z, i == 7 ? RED_GLASS : (i == 5 ? SEA_LANTERN : IRON_BARS));
            }
        }
    }

    private static int hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }

    private static void setBlock(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int y, int z, BlockState state) {
        if (y < MIN_Y || y >= MIN_Y + GEN_DEPTH) return;
        pos.set(x, y, z);
        chunk.setBlockState(pos, state, Block.UPDATE_NONE);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return (Math.abs(x) <= APRON_HALF && Math.abs(z) <= APRON_HALF) ? GROUND_Y + 1 : 0;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] states = new BlockState[GEN_DEPTH];
        for (int i = 0; i < GEN_DEPTH; i++) states[i] = AIR;
        if (Math.abs(x) <= APRON_HALF && Math.abs(z) <= APRON_HALF) {
            for (int y = FOUNDATION_BOTTOM_Y; y <= GROUND_Y; y++) {
                int idx = y - MIN_Y;
                if (idx >= 0 && idx < GEN_DEPTH) {
                    states[idx] = y == FOUNDATION_BOTTOM_Y ? BEDROCK : STONE;
                }
            }
        }
        return new NoiseColumn(MIN_Y, states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Neo-Tokyo / Japan Detailed Megacity (Doomsday Heroes)");
    }
}
