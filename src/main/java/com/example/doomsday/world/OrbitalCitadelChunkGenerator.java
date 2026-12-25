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
 * Deterministic, lag-free procedural ChunkGenerator for the Orbital Citadel megacity (376x376+ blocks).
 * Builds the entire futuristic planet-civilization layout chunk-by-chunk as players fly around:
 *   - Central Citadel Core spire (r~28, y=100..264) + soaring cyan energy beam pillar (y=265..318)
 *   - 4 Outer District Spires at (±110, 100, ±110) rising to y=215
 *   - Elevated glass-and-iron sky-bridges / monorail tubes with glowing cyan underside rail lines
 *   - Giant Orbital Ring (inner r=154, outer r=174, y=212..222) with observation strips & docking bays
 *   - 4 Geodesic Glass Biodomes with lush grass, trees, water pools, and curved cyan-tinted glass
 *   - Dark deepslate/basalt plazas crisscrossed with a glowing red transit grid & skyscraper blocks
 *   - 8 hovering futuristic starships/frigates orbiting at y=152..246 with cyan engines
 */
public class OrbitalCitadelChunkGenerator extends ChunkGenerator {
    public static final MapCodec<OrbitalCitadelChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
            ).apply(instance, OrbitalCitadelChunkGenerator::new));

    public static final int BASE_Y = 100;
    public static final int MIN_Y = -64;
    public static final int GEN_DEPTH = 384; // max Y = 319

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState DEEPSLATE_TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState POLISHED_DEEPSLATE = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState POLISHED_BASALT = Blocks.POLISHED_BASALT.defaultBlockState();
    private static final BlockState IRON = Blocks.IRON_BLOCK.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState SEA_LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState CYAN_GLASS = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
    private static final BlockState LIGHT_BLUE_GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    private static final BlockState TINTED_GLASS = Blocks.TINTED_GLASS.defaultBlockState();
    private static final BlockState RED_GLASS = Blocks.RED_STAINED_GLASS.defaultBlockState();
    private static final BlockState REDSTONE_BLOCK = Blocks.REDSTONE_BLOCK.defaultBlockState();
    private static final BlockState CYAN_CONCRETE = Blocks.CYAN_CONCRETE.defaultBlockState();
    private static final BlockState GRAY_CONCRETE = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final BlockState LIGHT_GRAY_CONCRETE = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState BLACK_CONCRETE = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState OAK_LOG = Blocks.OAK_LOG.defaultBlockState();
    private static final BlockState OAK_LEAVES = Blocks.OAK_LEAVES.defaultBlockState();
    private static final BlockState GLOWSTONE = Blocks.GLOWSTONE.defaultBlockState();

    private static final int[][] OUTER_SPIRES = {
            {110, 110}, {-110, 110}, {110, -110}, {-110, -110}
    };
    private static final int[][] BIODOMES = {
            {68, 0}, {-68, 0}, {0, 68}, {0, -68}
    };
    // Hovering starships: {centerX, centerY, centerZ, length, axis (0=X, 1=Z)}
    private static final int[][] STARSHIPS = {
            {142, 168, -42, 26, 0},
            {-142, 182, 36, 30, 0},
            {48, 196, 148, 28, 1},
            {-52, 160, -148, 24, 1},
            {192, 224, 12, 34, 1},
            {-190, 236, -18, 32, 1},
            {12, 244, 192, 28, 0},
            {-16, 152, -192, 26, 0}
    };

    private final NeoTokyoChunkGenerator neoTokyo;

    public OrbitalCitadelChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
        this.neoTokyo = new NeoTokyoChunkGenerator(biomeSource);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk) {
        // Solid Neo-Tokyo city world — no cave carvers.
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
    public int getSeaLevel() { return NeoTokyoChunkGenerator.GROUND_Y - 2; }

    @Override
    public int getMinY() { return MIN_Y; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
                                                        StructureManager structureManager, ChunkAccess chunk) {
        // Delegate straight to NeoTokyoChunkGenerator so even existing saves using the old codec
        // generate the full solid 512x512 Neo-Tokyo / Japan megacity instead of the old void platform.
        return this.neoTokyo.fillFromNoise(blender, randomState, structureManager, chunk);
    }

    private CompletableFuture<ChunkAccess> fillLegacyVoidCitadel(Blender blender, RandomState randomState,
                                                                 StructureManager structureManager, ChunkAccess chunk) {
        int startX = chunk.getPos().getMinBlockX();
        int startZ = chunk.getPos().getMinBlockZ();
        int endX = startX + 15;
        int endZ = startZ + 15;

        // Fast skip for chunks far outside the megacity + orbiting ships (r > 235)
        int maxAbs = Math.max(Math.max(Math.abs(startX), Math.abs(endX)), Math.max(Math.abs(startZ), Math.abs(endZ)));
        int minAbs = Math.min(Math.min(Math.abs(startX), Math.abs(endX)), Math.min(Math.abs(startZ), Math.abs(endZ)));
        if (minAbs > 235 && maxAbs > 250) {
            return CompletableFuture.completedFuture(chunk);
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = startX; x <= endX; x++) {
            for (int z = startZ; z <= endZ; z++) {
                double distSq = x * (double) x + z * (double) z;
                double dist = Math.sqrt(distSq);

                // 1. Main City Deck Plaza (r <= 188) + Glowing Red Transit Grid
                if (dist <= 188.0) {
                    buildPlazaColumn(chunk, pos, x, z, dist);
                }

                // 2. Central Citadel Core Spire + Vertical Cyan Energy Beam
                if (dist <= 30.0) {
                    buildCentralCitadel(chunk, pos, x, z, dist);
                }

                // 3. Safe Arrival Balcony at (0, 100, 34)
                if (Math.abs(x) <= 6 && z >= 29 && z <= 40) {
                    setBlock(chunk, pos, x, BASE_Y, z, (Math.abs(x) == 6 || z == 40) ? SEA_LANTERN : QUARTZ);
                    setBlock(chunk, pos, x, BASE_Y - 1, z, POLISHED_DEEPSLATE);
                    for (int y = BASE_Y + 1; y <= BASE_Y + 5; y++) {
                        setBlock(chunk, pos, x, y, z, AIR);
                    }
                    if ((Math.abs(x) == 6 || z == 40) && Math.abs(x) <= 6) {
                        setBlock(chunk, pos, x, BASE_Y + 1, z, CYAN_GLASS);
                    }
                }

                // 4. Four Outer District Spires (±110, ±110)
                for (int[] sp : OUTER_SPIRES) {
                    double dx = x - sp[0];
                    double dz = z - sp[1];
                    double sd = Math.sqrt(dx * dx + dz * dz);
                    if (sd <= 21.0) {
                        buildOuterSpire(chunk, pos, x, z, sd);
                    }
                }

                // 5. Four Geodesic Glass Biodomes (±68, 0) & (0, ±68)
                for (int[] bd : BIODOMES) {
                    double dx = x - bd[0];
                    double dz = z - bd[1];
                    double bdDist = Math.sqrt(dx * dx + dz * dz);
                    if (bdDist <= 22.5) {
                        buildBiodome(chunk, pos, x, z, (int) dx, (int) dz, bdDist);
                    }
                }

                // 6. Elevated Sky-Bridges / Monorail Tubes (y=128)
                buildSkyBridges(chunk, pos, x, z);

                // 7. Procedural District Skyscrapers between roads (outside central core, spires, biodomes)
                if (dist > 44.0 && dist < 176.0) {
                    buildSkyscraperColumn(chunk, pos, x, z, dist);
                }

                // 8. Giant Floating Orbital Ring (y=212..222, r=154..174)
                if (dist >= 152.0 && dist <= 176.0) {
                    buildOrbitalRing(chunk, pos, x, z, dist);
                }

                // 9. Orbiting Starships / Frigates
                for (int[] ship : STARSHIPS) {
                    buildStarshipColumn(chunk, pos, x, z, ship);
                }
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    private void buildPlazaColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, double dist) {
        // Tapered underside slab so the megacity looks like a sculpted orbital platform from below
        int depth = dist < 45.0 ? 12 : (dist < 120.0 ? 7 : 4);
        if (dist > 180.0) depth = 2;
        for (int y = BASE_Y - depth; y < BASE_Y; y++) {
            BlockState sub = (y == BASE_Y - depth && (x % 8 == 0 || z % 8 == 0)) ? SEA_LANTERN : POLISHED_BASALT;
            setBlock(chunk, pos, x, y, z, sub);
        }

        // Top deck with glowing recessed red transit grid every 24 blocks
        int mx = Math.floorMod(x, 24);
        int mz = Math.floorMod(z, 24);
        boolean isRoad = (mx <= 1 || mx >= 23 || mz <= 1 || mz >= 23);
        boolean isRedStrip = (mx == 0 || mz == 0);
        boolean isRim = dist >= 185.0;

        BlockState top;
        if (isRim) {
            top = (Math.floorMod(x + z, 4) == 0) ? SEA_LANTERN : IRON;
        } else if (isRedStrip) {
            top = RED_GLASS;
            setBlock(chunk, pos, x, BASE_Y - 1, z, REDSTONE_BLOCK);
        } else if (isRoad) {
            top = BLACK_CONCRETE;
        } else {
            top = ((x + z) & 3) == 0 ? POLISHED_DEEPSLATE : DEEPSLATE_TILE;
        }
        setBlock(chunk, pos, x, BASE_Y, z, top);
    }

    private void buildCentralCitadel(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, double dist) {
        // Multi-tiered metallic/quartz spire rising to y=264
        for (int y = BASE_Y; y <= 264; y++) {
            double radius;
            if (y < 128) radius = 28.0 - (y - BASE_Y) * 0.14;
            else if (y < 176) radius = 23.0 - (y - 128) * 0.18;
            else if (y < 224) radius = 15.0 - (y - 176) * 0.14;
            else radius = 9.0 - (y - 224) * 0.14;

            if (dist <= radius) {
                boolean isShell = dist >= radius - 1.6;
                boolean isFloor = (y % 16 == 0);
                boolean isCoreBeam = dist <= 1.8 && y >= 104;
                if (isCoreBeam) {
                    setBlock(chunk, pos, x, y, z, dist <= 0.8 ? SEA_LANTERN : CYAN_GLASS);
                } else if (isShell) {
                    boolean windowBand = (y % 6 == 2 || y % 6 == 3 || y % 6 == 4);
                    boolean fin = (Math.abs(x) <= 2 || Math.abs(z) <= 2 || Math.abs(Math.abs(x) - Math.abs(z)) <= 1);
                    if (fin) {
                        setBlock(chunk, pos, x, y, z, (y % 12 == 0) ? SEA_LANTERN : IRON);
                    } else if (windowBand) {
                        setBlock(chunk, pos, x, y, z, LIGHT_BLUE_GLASS);
                    } else {
                        setBlock(chunk, pos, x, y, z, (y % 8 == 0) ? CYAN_CONCRETE : QUARTZ);
                    }
                } else if (isFloor) {
                    setBlock(chunk, pos, x, y, z, GRAY_CONCRETE);
                }
            }
        }
        // Soaring vertical cyan energy beam above the spire crown (y=265..318)
        if (dist <= 2.4) {
            for (int y = 265; y <= 318; y++) {
                if (dist <= 1.1) {
                    setBlock(chunk, pos, x, y, z, (y % 4 == 0) ? SEA_LANTERN : LIGHT_BLUE_GLASS);
                } else if (y % 3 != 0) {
                    setBlock(chunk, pos, x, y, z, CYAN_GLASS);
                }
            }
        }
    }

    private void buildOuterSpire(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, double dist) {
        for (int y = BASE_Y; y <= 215; y++) {
            double t = (y - BASE_Y) / 115.0;
            double radius = 19.0 * (1.0 - t * 0.68);
            if (dist <= radius) {
                boolean isShell = dist >= radius - 1.5;
                if (isShell) {
                    if (y % 12 == 0) setBlock(chunk, pos, x, y, z, SEA_LANTERN);
                    else if (y % 4 == 2 || y % 4 == 3) setBlock(chunk, pos, x, y, z, CYAN_GLASS);
                    else setBlock(chunk, pos, x, y, z, (y < 140) ? IRON : QUARTZ);
                } else if (y % 18 == 0) {
                    setBlock(chunk, pos, x, y, z, LIGHT_GRAY_CONCRETE);
                }
            }
        }
        // Beacon crown
        if (dist <= 1.6) {
            for (int y = 216; y <= 258; y++) {
                setBlock(chunk, pos, x, y, z, dist <= 0.8 ? SEA_LANTERN : CYAN_GLASS);
            }
        }
    }

    private void buildBiodome(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, int dx, int dz, double dist) {
        double domeR = 21.0;
        // Lush park floor
        if (dist <= domeR) {
            setBlock(chunk, pos, x, BASE_Y - 1, z, DIRT);
            double pondDist = Math.hypot(dx - 5.0, dz + 3.0);
            if (pondDist <= 4.5) {
                setBlock(chunk, pos, x, BASE_Y, z, WATER);
            } else if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) {
                setBlock(chunk, pos, x, BASE_Y, z, QUARTZ);
            } else {
                setBlock(chunk, pos, x, BASE_Y, z, ((dx + dz) & 3) == 0 ? MOSS : GRASS);
            }
            // Small sculpted park trees inside each biodome
            int[][] treeOffsets = {{-8, -6}, {8, 8}, {-7, 9}, {10, -7}};
            for (int[] to : treeOffsets) {
                int tx = dx - to[0];
                int tz = dz - to[1];
                if (tx == 0 && tz == 0) {
                    for (int y = BASE_Y + 1; y <= BASE_Y + 5; y++) setBlock(chunk, pos, x, y, z, OAK_LOG);
                }
                int adx = Math.abs(tx), adz = Math.abs(tz);
                if (adx <= 2 && adz <= 2) {
                    for (int y = BASE_Y + 4; y <= BASE_Y + 6; y++) {
                        if (adx + adz <= (y == BASE_Y + 6 ? 1 : 3)) {
                            setBlock(chunk, pos, x, y, z, OAK_LEAVES);
                        }
                    }
                }
            }
            // Park lantern posts
            if ((dx == 3 && dz == 3) || (dx == -3 && dz == -3)) {
                setBlock(chunk, pos, x, BASE_Y + 1, z, IRON);
                setBlock(chunk, pos, x, BASE_Y + 2, z, GLOWSTONE);
            }
        }

        // Geodesic glass shell dome
        double hSq = domeR * domeR - dist * dist;
        if (hSq >= 0) {
            int topY = BASE_Y + (int) Math.round(Math.sqrt(hSq));
            int prevY = BASE_Y + (int) Math.round(Math.sqrt(Math.max(0, domeR * domeR - (dist + 1.0) * (dist + 1.0))));
            int minShellY = Math.max(BASE_Y + 1, prevY);
            for (int y = minShellY; y <= topY; y++) {
                boolean rib = (dx == 0 || dz == 0 || Math.abs(Math.abs(dx) - Math.abs(dz)) <= 1 || y % 6 == 0);
                setBlock(chunk, pos, x, y, z, rib ? IRON : (y % 4 == 0 ? LIGHT_BLUE_GLASS : GLASS));
            }
            if (dist <= 2.2) {
                setBlock(chunk, pos, x, topY, z, SEA_LANTERN);
            }
        }
    }

    private void buildSkyBridges(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z) {
        int bridgeY = 128;
        // Diagonal monorail tubes from central core to the 4 outer spires
        if (Math.abs(x) >= 22 && Math.abs(x) <= 104 && Math.abs(z) >= 22 && Math.abs(z) <= 104) {
            double diagDist = Math.abs(Math.abs(x) - Math.abs(z));
            if (diagDist <= 3.6) {
                boolean rail = diagDist <= 1.2;
                setBlock(chunk, pos, x, bridgeY - 1, z, rail ? SEA_LANTERN : IRON);
                setBlock(chunk, pos, x, bridgeY, z, rail ? CYAN_CONCRETE : QUARTZ);
                if (diagDist >= 2.6) {
                    setBlock(chunk, pos, x, bridgeY + 1, z, CYAN_GLASS);
                    setBlock(chunk, pos, x, bridgeY + 2, z, CYAN_GLASS);
                    setBlock(chunk, pos, x, bridgeY + 3, z, IRON);
                } else {
                    setBlock(chunk, pos, x, bridgeY + 3, z, GLASS);
                }
            }
        }
        // Perimeter sky-rail linking the 4 outer spires into a giant square loop at ±110
        int ax = Math.abs(x), az = Math.abs(z);
        boolean onX = (ax >= 107 && ax <= 113 && az <= 104);
        boolean onZ = (az >= 107 && az <= 113 && ax <= 104);
        if (onX || onZ) {
            int offset = onX ? Math.abs(ax - 110) : Math.abs(az - 110);
            setBlock(chunk, pos, x, bridgeY - 1, z, offset == 0 ? SEA_LANTERN : IRON);
            setBlock(chunk, pos, x, bridgeY, z, offset == 0 ? CYAN_CONCRETE : QUARTZ);
            if (offset == 3) {
                setBlock(chunk, pos, x, bridgeY + 1, z, CYAN_GLASS);
                setBlock(chunk, pos, x, bridgeY + 2, z, CYAN_GLASS);
                setBlock(chunk, pos, x, bridgeY + 3, z, IRON);
            } else if (offset <= 2) {
                setBlock(chunk, pos, x, bridgeY + 3, z, GLASS);
            }
        }
    }

    private void buildSkyscraperColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, double dist) {
        // Skip roads (every 24 blocks)
        int mx = Math.floorMod(x, 24);
        int mz = Math.floorMod(z, 24);
        if (mx <= 3 || mx >= 21 || mz <= 3 || mz >= 21) return;

        // Avoid outer spires and biodomes
        for (int[] sp : OUTER_SPIRES) {
            if (Math.hypot(x - sp[0], z - sp[1]) < 27.0) return;
        }
        for (int[] bd : BIODOMES) {
            if (Math.hypot(x - bd[0], z - bd[1]) < 27.0) return;
        }

        // Deterministic cell hash for varied skyscraper footprints & heights
        int cellX = Math.floorDiv(x, 24);
        int cellZ = Math.floorDiv(z, 24);
        int h = hash(cellX, cellZ);
        if ((h & 7) == 0) return; // occasional open plaza block

        int pad = 4 + ((h >>> 3) & 2);
        if (mx < pad || mx > 24 - pad || mz < pad || mz > 24 - pad) return;

        int maxHeight = 20 + Math.abs((h >>> 6) % 52);
        if (dist > 145.0) maxHeight = Math.min(maxHeight, 34);
        int topY = BASE_Y + maxHeight;

        boolean edgeX = (mx == pad || mx == 24 - pad);
        boolean edgeZ = (mz == pad || mz == 24 - pad);
        boolean isWall = edgeX || edgeZ;
        boolean isCorner = edgeX && edgeZ;

        BlockState body = ((h >>> 12) & 1) == 0 ? GRAY_CONCRETE : POLISHED_DEEPSLATE;
        BlockState trim = ((h >>> 13) & 1) == 0 ? IRON : QUARTZ;
        BlockState win = ((h >>> 14) & 3) == 0 ? CYAN_GLASS : TINTED_GLASS;

        for (int y = BASE_Y + 1; y <= topY; y++) {
            if (y == topY) {
                setBlock(chunk, pos, x, y, z, isWall ? SEA_LANTERN : trim);
            } else if (isCorner) {
                setBlock(chunk, pos, x, y, z, (y % 10 == 0) ? SEA_LANTERN : trim);
            } else if (isWall) {
                setBlock(chunk, pos, x, y, z, (y % 4 == 2 || y % 4 == 3) ? win : body);
            }
        }
    }

    private void buildOrbitalRing(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, double dist) {
        double ringCenter = 164.0;
        double rd = Math.abs(dist - ringCenter);
        double ang = Math.atan2(z, x);
        // 8 docking bays widening outward slightly around the halo ring
        double bayMod = Math.abs(Math.sin(ang * 4.0));
        double halfWidth = bayMod < 0.14 ? 12.0 : 9.0;
        if (rd > halfWidth) return;

        for (int y = 212; y <= 222; y++) {
            boolean outerWall = rd >= halfWidth - 1.5;
            boolean floorOrRoof = (y == 212 || y == 222);
            if (floorOrRoof) {
                BlockState bs = (rd <= 1.2 || (y == 212 && rd >= halfWidth - 2.0)) ? SEA_LANTERN
                        : (rd <= 4.0 ? QUARTZ : IRON);
                setBlock(chunk, pos, x, y, z, bs);
            } else if (outerWall) {
                if (y >= 215 && y <= 219) setBlock(chunk, pos, x, y, z, CYAN_GLASS);
                else setBlock(chunk, pos, x, y, z, IRON);
            } else if (bayMod < 0.08 && y == 213) {
                setBlock(chunk, pos, x, y, z, CYAN_CONCRETE);
            }
        }
        // Subtle thruster/beacon pylons on the docking bays
        if (bayMod < 0.05 && rd >= 8.0 && rd <= 10.0) {
            for (int y = 205; y <= 211; y++) {
                setBlock(chunk, pos, x, y, z, y == 205 ? SEA_LANTERN : IRON);
            }
            for (int y = 223; y <= 229; y++) {
                setBlock(chunk, pos, x, y, z, y == 229 ? SEA_LANTERN : IRON);
            }
        }
    }

    private void buildStarshipColumn(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, int[] ship) {
        int cx = ship[0], cy = ship[1], cz = ship[2], len = ship[3], axis = ship[4];
        int along = axis == 0 ? (x - cx) : (z - cz);
        int across = axis == 0 ? (z - cz) : (x - cx);
        int halfL = len / 2;
        if (Math.abs(along) > halfL + 1 || Math.abs(across) > 7) return;

        double t = (double) along / halfL; // -1 (aft) .. +1 (bow)
        double hullW = (t > 0 ? (1.0 - t * 0.82) : (1.0 + t * 0.25)) * 4.5;
        double hullH = (t > 0 ? (1.0 - t * 0.65) : 0.9) * 3.0;

        int aa = Math.abs(across);
        if (aa <= hullW) {
            int ih = Math.max(1, (int) Math.round(hullH));
            for (int dy = -ih; dy <= ih; dy++) {
                boolean engine = along <= -halfL + 1 && aa <= 3 && Math.abs(dy) <= 1;
                if (engine) {
                    setBlock(chunk, pos, x, cy + dy, z, (along == -halfL) ? SEA_LANTERN : CYAN_GLASS);
                } else if (dy == ih && along >= -2 && along <= 3 && aa <= 1) {
                    setBlock(chunk, pos, x, cy + dy + 1, z, LIGHT_BLUE_GLASS); // bridge canopy
                    setBlock(chunk, pos, x, cy + dy, z, IRON);
                } else if (Math.abs(dy) == ih || aa >= hullW - 1.1) {
                    setBlock(chunk, pos, x, cy + dy, z, (aa == 0 && dy == 0) ? SEA_LANTERN : (dy < 0 ? GRAY_CONCRETE : QUARTZ));
                }
            }
        }
        // Swept side wings near mid-aft
        if (along >= -halfL + 4 && along <= 2 && aa > hullW && aa <= 7) {
            setBlock(chunk, pos, x, cy, z, IRON);
            if (aa == 7) setBlock(chunk, pos, x, cy, z, SEA_LANTERN);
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
        return this.neoTokyo.getBaseHeight(x, z, type, level, random);
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        return this.neoTokyo.getBaseColumn(x, z, level, random);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        this.neoTokyo.addDebugScreenInfo(info, random, pos);
    }
}
