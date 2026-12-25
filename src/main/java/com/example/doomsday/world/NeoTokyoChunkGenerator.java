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
 * Deterministic, lag-free procedural ChunkGenerator for the solid Neo-Tokyo / Japan megacity.
 *
 * Key guarantees:
 *   - Solid, continuous bedrock-to-street foundation across the entire city footprint
 *     (x: -256..256, z: -256..256, extended apron out to ±304) so nothing ever falls into the void:
 *       y = 55     : BEDROCK
 *       y = 56..62 : DEEPSLATE / STONE foundation
 *       y = 63     : POLISHED_DEEPSLATE / STONE roadbed
 *       y = 64     : Asphalt roads, crosswalks, stone paths, grass, koi pond water
 *   - Shibuya Neon Crossing at (0, 64, 0): wide zebra crosswalks, traffic lights,
 *     glowing neon billboards, open-front ramen stalls, and walkable hollow skyscrapers.
 *   - Kyoto Temple & Shrine Quarter (-118, 64, -118): red Torii gates, stone paths,
 *     cherry blossom trees, koi pond with arched bridge, and a 5-tiered walkable Pagoda.
 *   - Tokyo Tower / Skytree Spire (128, 64, -118): soaring red-and-white lattice tower to y=230
 *     with lower & upper glass observation decks.
 *   - Citadel Overlook Arena (0, 64, 128): grand circular showdown plaza beneath a floating neon halo ring.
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

    // Hardcoded district landmarks shared by OrbitalCitadelDimension, MissionManager, and WorldEventManager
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
    private static final BlockState DEEPSLATE_TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState BLACK_CONCRETE = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState GRAY_CONCRETE = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final BlockState LIGHT_GRAY_CONCRETE = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState WHITE_CONCRETE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState RED_CONCRETE = Blocks.RED_CONCRETE.defaultBlockState();
    private static final BlockState CYAN_CONCRETE = Blocks.CYAN_CONCRETE.defaultBlockState();
    private static final BlockState MAGENTA_CONCRETE = Blocks.MAGENTA_CONCRETE.defaultBlockState();
    private static final BlockState PINK_CONCRETE = Blocks.PINK_CONCRETE.defaultBlockState();
    private static final BlockState YELLOW_CONCRETE = Blocks.YELLOW_CONCRETE.defaultBlockState();
    private static final BlockState LIME_CONCRETE = Blocks.LIME_CONCRETE.defaultBlockState();
    private static final BlockState BLUE_CONCRETE = Blocks.BLUE_CONCRETE.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    private static final BlockState STONE_BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState SAND = Blocks.SAND.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    private static final BlockState LIGHT_BLUE_GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    private static final BlockState CYAN_GLASS = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
    private static final BlockState IRON = Blocks.IRON_BLOCK.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState SEA_LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState GLOWSTONE = Blocks.GLOWSTONE.defaultBlockState();
    private static final BlockState SHROOMLIGHT = Blocks.SHROOMLIGHT.defaultBlockState();
    private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState OAK_PLANKS = Blocks.OAK_PLANKS.defaultBlockState();
    private static final BlockState DARK_OAK_PLANKS = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState SPRUCE_PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState BLACKSTONE_BRICKS = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState CHERRY_LOG = Blocks.CHERRY_LOG.defaultBlockState();
    private static final BlockState CHERRY_LEAVES = Blocks.CHERRY_LEAVES.defaultBlockState();
    private static final BlockState RED_GLASS = Blocks.RED_STAINED_GLASS.defaultBlockState();

    // Cherry blossom tree centers across the Kyoto quarter
    private static final int[][] CHERRY_TREES = {
            {-72, -62}, {-88, -80}, {-66, -112}, {-148, -124}, {-92, -138},
            {-158, -148}, {-84, -158}, {-162, -68}, {-104, -64}, {-136, -162}
    };

    // Open-front Ramen Stalls around Shibuya side plazas: {originX, originZ, faceEast (1=X, 0=Z)}
    private static final int[][] RAMEN_STALLS = {
            {15, -26, 0}, {-23, -26, 0}, {15, 19, 0}, {-23, 19, 0},
            {26, 14, 1}, {-33, 14, 1}
    };

    // Red Torii gates lining the Kyoto shrine approach path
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
        // Managed by MissionManager & WorldEventManager.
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

        // Skip far-out chunks cleanly beyond the solid apron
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

                // 1. Continuous solid bedrock-to-street foundation everywhere inside the footprint (ZERO void!)
                buildSolidFoundation(chunk, pos, x, z, insideCity);

                if (!insideCity) continue;

                boolean inKyoto = (x >= -184 && x <= -48 && z >= -184 && z <= -48);
                boolean inTowerYard = Math.hypot(x - TOWER_X, z - TOWER_Z) <= 36.0;
                boolean inOverlook = Math.hypot(x - OVERLOOK_X, z - OVERLOOK_Z) <= 30.0;

                // 2. Ground surface layer (y=64)
                if (inKyoto) {
                    buildKyotoGround(chunk, pos, x, z);
                } else if (inOverlook) {
                    buildOverlookGround(chunk, pos, x, z);
                } else if (inTowerYard) {
                    buildTowerGround(chunk, pos, x, z);
                } else {
                    buildShibuyaGround(chunk, pos, x, z);
                }

                // 3. Shibuya Neon Crossing corner traffic lights & central clear landing zone
                buildTrafficLights(chunk, pos, x, z);

                // 4. Open-front Ramen Stalls
                for (int[] stall : RAMEN_STALLS) {
                    buildRamenStallColumn(chunk, pos, x, z, stall[0], stall[1], stall[2] == 1);
                }

                // 5. Kyoto Red Torii Gates, Cherry Blossom Trees, Koi Bridge, & 5-Tier Walkable Pagoda
                if (inKyoto) {
                    for (int tz : TORII_Z) {
                        buildToriiGateColumn(chunk, pos, x, z, KYOTO_X, tz);
                    }
                    for (int[] tr : CHERRY_TREES) {
                        buildCherryTreeColumn(chunk, pos, x, z, tr[0], tr[1]);
                    }
                    buildPagodaColumn(chunk, pos, x, z);
                    buildKoiBridgeColumn(chunk, pos, x, z);
                }

                // 6. Tokyo Tower / Skytree Lattice Spire (y=64..230)
                if (inTowerYard) {
                    buildTokyoTowerColumn(chunk, pos, x, z);
                }

                // 7. Walkable hollow skyscrapers with glowing neon billboards on Shibuya & outer blocks
                if (!inKyoto && !inTowerYard && !inOverlook) {
                    buildSkyscraperColumn(chunk, pos, x, z);
                }

                // 8. Dramatic floating neon halo ring overhead above the Overlook / central skyline
                double ringDist = Math.hypot(x - OVERLOOK_X, z - OVERLOOK_Z);
                if (ringDist >= 24.0 && ringDist <= 31.0) {
                    buildHaloRingColumn(chunk, pos, x, z, ringDist);
                }

                // 9. City perimeter seawall edge marker right at |x|==256 or |z|==256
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

        // Grid avenues every 40 blocks outside the central crossing
        int gx = Math.floorMod(x + 20, 40);
        int gz = Math.floorMod(z + 20, 40);
        boolean gridRoad = (gx <= 5 || gx >= 35 || gz <= 5 || gz >= 35);

        if (mainRoadX && mainRoadZ) {
            // Wide central Shibuya Crossing intersection — clean dark asphalt with center glowing inlay
            if (ax <= 1 && az <= 1) {
                setBlock(chunk, pos, x, GROUND_Y, z, (ax == 0 && az == 0) ? SEA_LANTERN : WHITE_CONCRETE);
            } else {
                setBlock(chunk, pos, x, GROUND_Y, z, BLACK_CONCRETE);
            }
            return;
        }

        // Bold white zebra crosswalks bordering all 4 arms of Shibuya Crossing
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

        // Sidewalks bordering main roads
        if ((ax >= 11 && ax <= 13) || (az >= 11 && az <= 13)) {
            boolean trim = (ax == 13 || az == 13) && Math.floorMod(x + z, 10) == 0;
            setBlock(chunk, pos, x, GROUND_Y, z, trim ? SEA_LANTERN : LIGHT_GRAY_CONCRETE);
            return;
        }

        if (gridRoad) {
            boolean centerDash = (gx == 0 && Math.floorMod(z, 6) < 3) || (gz == 0 && Math.floorMod(x, 6) < 3);
            setBlock(chunk, pos, x, GROUND_Y, z, centerDash ? WHITE_CONCRETE : GRAY_CONCRETE);
        } else {
            // Sidewalk / plaza tile under & around buildings
            setBlock(chunk, pos, x, GROUND_Y, z, ((x + z) & 3) == 0 ? POLISHED_DEEPSLATE : DEEPSLATE_TILE);
        }
    }

    private void buildTrafficLights(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        int[][] poles = {{12, 12}, {-12, 12}, {12, -12}, {-12, -12}};
        for (int[] p : poles) {
            if (x == p[0] && z == p[1]) {
                for (int y = GROUND_Y + 1; y <= GROUND_Y + 7; y++) {
                    setBlock(chunk, pos, x, y, z, BLACK_CONCRETE);
                }
                setBlock(chunk, pos, x, GROUND_Y + 8, z, SEA_LANTERN);
            } else if (z == p[1] && Math.abs(x - p[0]) >= 1 && Math.abs(x - p[0]) <= 4
                    && Math.abs(x) < Math.abs(p[0])) {
                setBlock(chunk, pos, x, GROUND_Y + 6, z, BLACK_CONCRETE);
                int d = Math.abs(x - p[0]);
                if (d == 2) setBlock(chunk, pos, x, GROUND_Y + 5, z, RED_CONCRETE);
                if (d == 3) setBlock(chunk, pos, x, GROUND_Y + 5, z, YELLOW_CONCRETE);
                if (d == 4) setBlock(chunk, pos, x, GROUND_Y + 5, z, LIME_CONCRETE);
            }
        }
    }

    private void buildRamenStallColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos,
                                       int x, int z, int ox, int oz, boolean rotated) {
        int lx = rotated ? (z - oz) : (x - ox);
        int lz = rotated ? (x - ox) : (z - oz);
        if (lx < 0 || lx > 7 || lz < 0 || lz > 4) return;

        // Warm wooden deck floor
        setBlock(chunk, pos, x, GROUND_Y, z, SPRUCE_PLANKS);

        // Open front (lz == 0), back & side walls
        boolean backWall = (lz == 4);
        boolean sideWall = (lx == 0 || lx == 7);
        boolean cornerPost = (lx == 0 || lx == 7) && lz == 0;

        if (backWall || (sideWall && lz >= 1)) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, OAK_PLANKS);
            setBlock(chunk, pos, x, GROUND_Y + 2, z, (lz == 4 && lx >= 2 && lx <= 5) ? YELLOW_CONCRETE : OAK_PLANKS);
            setBlock(chunk, pos, x, GROUND_Y + 3, z, DARK_OAK_PLANKS);
        }
        if (cornerPost) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, DARK_OAK_PLANKS);
            setBlock(chunk, pos, x, GROUND_Y + 2, z, DARK_OAK_PLANKS);
            setBlock(chunk, pos, x, GROUND_Y + 3, z, SHROOMLIGHT); // red/warm hanging lantern
        }
        // Service counter along open front
        if (lz == 1 && lx >= 1 && lx <= 6) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, DARK_OAK_PLANKS);
        }
        // Sloped dark roof + glowing sign banner
        setBlock(chunk, pos, x, GROUND_Y + 4, z, (lz == 0 && (lx == 2 || lx == 5)) ? RED_CONCRETE : BLACKSTONE_BRICKS);
        if (lz == 0 && lx >= 2 && lx <= 5) {
            setBlock(chunk, pos, x, GROUND_Y + 5, z, (lx == 3 || lx == 4) ? SHROOMLIGHT : RED_CONCRETE);
        }
    }

    private void buildKyotoGround(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        // Stone border around Kyoto Quarter
        if (x == -184 || x == -48 || z == -184 || z == -48) {
            setBlock(chunk, pos, x, GROUND_Y, z, STONE_BRICKS);
            if ((Math.abs(x) % 12 == 0 || Math.abs(z) % 12 == 0)) {
                setBlock(chunk, pos, x, GROUND_Y + 1, z, STONE_BRICKS);
                setBlock(chunk, pos, x, GROUND_Y + 2, z, SHROOMLIGHT);
            }
            return;
        }

        // Koi pond (solid basin at y=62..63, water at y=64)
        boolean inPond = (x >= -160 && x <= -126 && z >= -98 && z <= -70);
        if (inPond) {
            setBlock(chunk, pos, x, GROUND_Y - 2, z, STONE_BRICKS);
            setBlock(chunk, pos, x, GROUND_Y - 1, z,
                    ((x + z) % 11 == 0) ? SEA_LANTERN : SAND);
            setBlock(chunk, pos, x, GROUND_Y, z, WATER);
            return;
        }

        // Main north-south shrine path leading straight to the Pagoda
        boolean mainPath = Math.abs(x - KYOTO_X) <= 3 && z >= -142 && z <= -48;
        // East connector path toward Shibuya
        boolean eastPath = Math.abs(z - (-62)) <= 2 && x >= KYOTO_X && x <= -48;

        if (mainPath || eastPath) {
            setBlock(chunk, pos, x, GROUND_Y, z, ((x + z) & 1) == 0 ? STONE_BRICKS : GRAVEL);
            // Warm stone path lanterns along outer edges
            if (mainPath && Math.abs(x - KYOTO_X) == 3 && Math.floorMod(z, 12) == 0) {
                setBlock(chunk, pos, x, GROUND_Y + 1, z, STONE_BRICKS);
                setBlock(chunk, pos, x, GROUND_Y + 2, z, SHROOMLIGHT);
            }
            return;
        }

        setBlock(chunk, pos, x, GROUND_Y, z, ((hash(x, z) & 3) == 0) ? MOSS : GRASS);
    }

    private void buildToriiGateColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos,
                                      int x, int z, int cx, int cz) {
        if (Math.abs(z - cz) > 1) return;
        int dx = Math.abs(x - cx);
        if (dx > 7) return;

        // Twin vermilion pillars with black stone bases
        if (dx == 4 && z == cz) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, BLACK_CONCRETE);
            for (int y = GROUND_Y + 2; y <= GROUND_Y + 8; y++) {
                setBlock(chunk, pos, x, y, z, RED_CONCRETE);
            }
        }
        // Lower tie beam (nuki)
        if (dx <= 6 && z == cz) {
            setBlock(chunk, pos, x, GROUND_Y + 7, z, RED_CONCRETE);
        }
        // Upper sweeping lintel (kasagi)
        if (dx <= 7) {
            if (z == cz) setBlock(chunk, pos, x, GROUND_Y + 9, z, RED_CONCRETE);
            setBlock(chunk, pos, x, GROUND_Y + 10, z, BLACK_CONCRETE);
            if (dx == 0 && z == cz) {
                setBlock(chunk, pos, x, GROUND_Y + 8, z, GOLD); // central shrine plaque
            }
        }
    }

    private void buildCherryTreeColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos,
                                       int x, int z, int tx, int tz) {
        int dx = x - tx;
        int dz = z - tz;
        int distSq = dx * dx + dz * dz;
        if (distSq > 16) return;

        if (dx == 0 && dz == 0) {
            for (int y = GROUND_Y + 1; y <= GROUND_Y + 6; y++) {
                setBlock(chunk, pos, x, y, z, CHERRY_LOG);
            }
        }
        // Layered blooming canopy
        if (distSq <= 12) {
            setBlock(chunk, pos, x, GROUND_Y + 5, z, CHERRY_LEAVES);
            setBlock(chunk, pos, x, GROUND_Y + 6, z, CHERRY_LEAVES);
        }
        if (distSq <= 6) {
            setBlock(chunk, pos, x, GROUND_Y + 7, z, CHERRY_LEAVES);
        }
        if (distSq <= 2) {
            setBlock(chunk, pos, x, GROUND_Y + 8, z, CHERRY_LEAVES);
        }
    }

    private void buildKoiBridgeColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        // Small arched wooden bridge spanning the koi pond at z=-84
        if (x < -160 || x > -126 || Math.abs(z - (-84)) > 2) return;
        double t = (x - (-143.0)) / 17.0;
        int archY = GROUND_Y + 1 + (int) Math.round(Math.max(0.0, 1.0 - t * t) * 2.2);
        setBlock(chunk, pos, x, archY, z, OAK_PLANKS);
        if (Math.abs(z - (-84)) == 2) {
            setBlock(chunk, pos, x, archY + 1, z, RED_CONCRETE);
            if (Math.floorMod(x, 6) == 0) {
                setBlock(chunk, pos, x, archY + 2, z, SHROOMLIGHT);
            }
        }
    }

    private void buildPagodaColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        int dx = Math.abs(x - PAGODA_X);
        int dz = Math.abs(z - PAGODA_Z);
        if (dx > 16 || dz > 16) return;

        // Stone foundation plinth
        if (dx <= 13 && dz <= 13) {
            setBlock(chunk, pos, x, GROUND_Y + 1, z, STONE_BRICKS);
            setBlock(chunk, pos, x, GROUND_Y + 2, z, POLISHED_DEEPSLATE);
        }

        // 5 stacked walkable pagoda tiers
        for (int tier = 0; tier < 5; tier++) {
            int baseY = GROUND_Y + 3 + tier * 8;
            int wallR = 11 - tier * 2;
            int eaveR = wallR + 3;

            // Hollow walkable interior walls + glowing ceiling
            if (dx <= wallR && dz <= wallR) {
                boolean isCorner = (dx == wallR && dz == wallR);
                boolean isWall = (dx == wallR || dz == wallR);
                boolean southDoor = (tier == 0 && z == PAGODA_Z + wallR && dx <= 2);

                for (int dy = 0; dy <= 5; dy++) {
                    int y = baseY + dy;
                    if (dy == 0) {
                        setBlock(chunk, pos, x, y, z, DARK_OAK_PLANKS);
                    } else if (isWall && !(southDoor && dy <= 4)) {
                        if (isCorner || dy == 5) {
                            setBlock(chunk, pos, x, y, z, RED_CONCRETE);
                        } else if (dy == 2 || dy == 3) {
                            setBlock(chunk, pos, x, y, z, (dx == 0 || dz == 0) ? GLOWSTONE : WHITE_CONCRETE);
                        } else {
                            setBlock(chunk, pos, x, y, z, WHITE_CONCRETE);
                        }
                    } else if (dy == 5 && dx == 0 && dz == 0) {
                        setBlock(chunk, pos, x, y, z, SHROOMLIGHT);
                    } else {
                        setBlock(chunk, pos, x, y, z, AIR);
                    }
                }
            }

            // Sweeping dark-tiled upturned eave roof
            if (dx <= eaveR && dz <= eaveR) {
                int roofY = baseY + 6;
                if (dx == eaveR && dz == eaveR) {
                    setBlock(chunk, pos, x, roofY + 1, z, BLACKSTONE_BRICKS);
                } else {
                    setBlock(chunk, pos, x, roofY, z,
                            (dx == eaveR || dz == eaveR) ? BLACK_CONCRETE : BLACKSTONE_BRICKS);
                }
                if (dx <= wallR + 1 && dz <= wallR + 1) {
                    setBlock(chunk, pos, x, roofY + 1, z, BLACKSTONE_BRICKS);
                }
            }
        }

        // Golden finial spire crowning the Pagoda
        if (dx == 0 && dz == 0) {
            for (int y = GROUND_Y + 43; y <= GROUND_Y + 52; y++) {
                setBlock(chunk, pos, x, y, z, y == GROUND_Y + 52 ? SEA_LANTERN : GOLD);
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

        for (int y = GROUND_Y + 1; y <= 230; y++) {
            // Paint classic red-and-white horizontal aviation bands
            BlockState towerMat = (((y - GROUND_Y) / 18) % 2 == 0) ? RED_CONCRETE : WHITE_CONCRETE;

            if (y <= 118) {
                // Wide splayed 4-legged lattice base
                double t = (y - GROUND_Y) / 54.0;
                int legDist = (int) Math.round(18.0 * (1.0 - t * 0.58));
                boolean inLeg = (Math.abs(adx - legDist) <= 2 && Math.abs(adz - legDist) <= 2);
                boolean crossBrace = ((y % 12 == 0) && (adx == legDist && adz <= legDist || adz == legDist && adx <= legDist));
                if (inLeg || crossBrace) {
                    setBlock(chunk, pos, x, y, z, (y % 24 == 0 && inLeg) ? SEA_LANTERN : towerMat);
                }
            } else if (y <= 126) {
                // Lower Main Observation Deck (glass-wrapped, hollow walkable interior)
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
                // Tapered upper lattice shaft
                double t = (y - 126.0) / 50.0;
                int r = (int) Math.round(7.5 * (1.0 - t * 0.45));
                boolean corner = Math.abs(adx - r) <= 1 && Math.abs(adz - r) <= 1;
                boolean ring = (y % 10 == 0) && (adx == r && adz <= r || adz == r && adx <= r);
                if (corner || ring) {
                    setBlock(chunk, pos, x, y, z, towerMat);
                }
            } else if (y <= 184) {
                // Upper Skydeck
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
                // Glowing Skytree/Tower antenna mast soaring to y=230
                if (adx == 0 && adz == 0) {
                    setBlock(chunk, pos, x, y, z, (y % 8 == 0 || y >= 228) ? SEA_LANTERN : WHITE_CONCRETE);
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

    private void buildSkyscraperColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        // Keep central Shibuya Crossing & main boulevards clear
        if (Math.abs(x) <= 15 || Math.abs(z) <= 15) return;

        int cellX = Math.floorDiv(x + 20, 40);
        int cellZ = Math.floorDiv(z + 20, 40);
        int gx = Math.floorMod(x + 20, 40);
        int gz = Math.floorMod(z + 20, 40);

        // Building footprint leaves wide walkable streets & alleys around each tower
        if (gx < 8 || gx > 32 || gz < 8 || gz > 32) return;

        // Avoid blocking Ramen stalls around Shibuya corners
        for (int[] stall : RAMEN_STALLS) {
            if (x >= stall[0] - 2 && x <= stall[0] + 9 && z >= stall[1] - 2 && z <= stall[1] + 9) return;
        }

        int h = hash(cellX, cellZ);
        int maxH = 88 + Math.floorMod(h, 64); // Skyscrapers from y=88 up to y=151
        if (Math.abs(x) < 60 && Math.abs(z) < 60) {
            maxH += 18; // Extra tall towers framing Shibuya Neon Crossing!
        }

        boolean isEdgeX = (gx == 8 || gx == 32);
        boolean isEdgeZ = (gz == 8 || gz == 32);
        boolean isShell = isEdgeX || isEdgeZ;
        boolean isCorner = isEdgeX && isEdgeZ;
        boolean doorway = (isEdgeZ && gx >= 19 && gx <= 21) || (isEdgeX && gz >= 19 && gz <= 21);

        BlockState[] neonPalette = {CYAN_CONCRETE, MAGENTA_CONCRETE, PINK_CONCRETE, YELLOW_CONCRETE, BLUE_CONCRETE, RED_CONCRETE};
        BlockState neon = neonPalette[Math.floorMod(h >> 4, neonPalette.length)];
        BlockState frame = (Math.floorMod(h >> 8, 2) == 0) ? GRAY_CONCRETE : POLISHED_DEEPSLATE;
        BlockState window = (Math.floorMod(h >> 10, 2) == 0) ? LIGHT_BLUE_GLASS : GLASS;

        for (int y = GROUND_Y + 1; y <= maxH; y++) {
            int relY = y - GROUND_Y;
            if (y == maxH) {
                setBlock(chunk, pos, x, y, z, isShell ? frame : DEEPSLATE_TILE);
                if (isCorner) setBlock(chunk, pos, x, y + 1, z, RED_GLASS);
                continue;
            }
            if (isShell) {
                if (relY <= 4 && doorway) {
                    setBlock(chunk, pos, x, y, z, AIR); // Walkable open ground-floor entrance!
                } else if (isCorner || relY % 6 == 0) {
                    setBlock(chunk, pos, x, y, z, frame);
                } else if (relY >= 12 && relY <= 22 && ((isEdgeX && gz >= 14 && gz <= 26) || (isEdgeZ && gx >= 14 && gx <= 26))) {
                    // Glowing Neon Billboard wrap on towers!
                    setBlock(chunk, pos, x, y, z, (relY == 17) ? SEA_LANTERN : neon);
                } else {
                    setBlock(chunk, pos, x, y, z, window);
                }
            } else if (relY % 6 == 0) {
                // Hollow walkable interior floors
                setBlock(chunk, pos, x, y, z, (gx == 20 && gz == 20) ? SEA_LANTERN : LIGHT_GRAY_CONCRETE);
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
        info.add("Neo-Tokyo / Japan Megacity (Doomsday Heroes)");
    }
}
