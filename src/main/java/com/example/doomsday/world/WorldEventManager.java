package com.example.doomsday.world;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.entity.CityCivilianEntity;
import com.example.doomsday.entity.DoombotEntity;
import com.example.doomsday.entity.DroneStrikerEntity;
import com.example.doomsday.entity.InfinityShardEntity;
import com.example.doomsday.entity.ModEntities;
import com.example.doomsday.entity.TransitTerminalEntity;
import com.example.doomsday.mission.MissionManager;
import com.example.doomsday.network.OpenFastTravelS2C;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.SyncOpenWorldS2C;
import com.example.doomsday.network.VfxType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Open-World Superhero Sandbox Manager:
 *  - Dynamic Street Crimes (Ambush, Rooftop Drone Strike, Shrine Disturbance) with BEACON_PING VFX
 *  - Persistent per-player Hero Reputation / Alignment (+ Enforcer Patrol drones when low rep)
 *  - 4 District Fast-Travel Terminals + Quick-Travel warp handling
 *  - 16 Hidden Infinity Shards / Stark Data Cores granting passive energy regen & loot
 *  - Lightweight ambient skyline traffic light streaks (SKY_TRAFFIC_STREAK VFX)
 */
public final class WorldEventManager {
    public record TerminalDef(String id, int bit, String name, String subtitle,
                              int defaultOffsetX, int defaultOffsetZ, int accentArgb) {}

    public static final int SAFE_CITY_BOUND = 240;

    public static final List<TerminalDef> TERMINALS = List.of(
            new TerminalDef("shibuya", 1, "Shibuya Neon Crossing", "Central Plaza",
                    NeoTokyoChunkGenerator.SHIBUYA_X, NeoTokyoChunkGenerator.SHIBUYA_Z, 0xFF3DA5FF),
            new TerminalDef("kyoto", 2, "Kyoto Torii Shrine", "Traditional Quarter",
                    NeoTokyoChunkGenerator.KYOTO_X, NeoTokyoChunkGenerator.KYOTO_Z, 0xFFFF2B55),
            new TerminalDef("tokyo_tower", 4, "Tokyo Tower Plaza", "Aerial Spire Hub",
                    NeoTokyoChunkGenerator.TOWER_X, NeoTokyoChunkGenerator.TOWER_Z + 32, 0xFF42E8FF),
            new TerminalDef("citadel_overlook", 8, "Citadel Overlook", "Outer Orbital Ring",
                    NeoTokyoChunkGenerator.OVERLOOK_X, NeoTokyoChunkGenerator.OVERLOOK_Z, 0xFF32FF72)
    );

    private static final AttachmentType<ReputationData> DATA = AttachmentRegistry.create(
            DoomsdayHeroes.id("reputation"),
            b -> b.persistent(ReputationData.CODEC).copyOnDeath().initializer(ReputationData::new));

    private static final Map<String, Vec3> TERMINAL_POSITIONS = new HashMap<>();
    private static final Map<UUID, ActiveCrime> ACTIVE_CRIMES = new HashMap<>();
    private static final Map<UUID, Integer> NEXT_CRIME_TICK = new HashMap<>();
    private static final Map<UUID, Integer> ENFORCER_COOLDOWN = new HashMap<>();
    private static final Map<UUID, Integer> ALERT_TICKS = new HashMap<>();
    private static final Map<UUID, String> ALERT_TEXT = new HashMap<>();
    private static final Map<UUID, Long> CIV_ATTACK_COOLDOWN = new HashMap<>();
    private static final Map<UUID, Integer> ARRIVAL_GRACE_UNTIL = new HashMap<>();

    private static int serverTick = 0;

    private WorldEventManager() {}

    public static void grantArrivalGrace(ServerPlayer player, int ticks) {
        ARRIVAL_GRACE_UNTIL.put(player.getUUID(), serverTick + ticks);
    }

    /**
     * Keeps Neo-Tokyo feeling truly alive with 20–35 visible CityCivilianEntity NPCs along sidewalks,
     * crosswalks, and Kyoto shrine paths (hard-capped at 32 nearby so FPS stays high).
     */
    public static void ensureLivingCivilians(ServerLevel level, Vec3 around, boolean includeQuestGivers) {
        if (!isWithinSafeCityBounds(around.x, around.z)) return;
        int nearby36 = level.getEntitiesOfClass(CityCivilianEntity.class,
                new AABB(around, around).inflate(36.0)).size();
        int nearby64 = level.getEntitiesOfClass(CityCivilianEntity.class,
                new AABB(around, around).inflate(64.0)).size();
        if (nearby64 >= 32 || (!includeQuestGivers && nearby36 >= 8)) return;

        if (includeQuestGivers && nearby36 < 3) {
            String[][] givers = {
                    {"Shrine Keeper Akira", "shrine_chaos"},
                    {"Officer Takahashi", "neon_ambush"},
                    {"Engineer Sato", "skyline_strike"}
            };
            double[][] offsets = {
                    {NeoTokyoChunkGenerator.KYOTO_X + 0.5, NeoTokyoChunkGenerator.KYOTO_Z + 6.5},
                    {6.5, 12.5},
                    {NeoTokyoChunkGenerator.TOWER_X + 0.5, NeoTokyoChunkGenerator.TOWER_Z + 28.5}
            };
            for (int i = 0; i < givers.length; i++) {
                int gx = (int) Math.floor(offsets[i][0]);
                int gz = (int) Math.floor(offsets[i][1]);
                level.getChunk(gx >> 4, gz >> 4);
                int gy = findSolidGroundY(level, gx, gz);
                if (gy < 0) continue;
                CityCivilianEntity g = ModEntities.CITY_CIVILIAN.create(level, EntitySpawnReason.EVENT);
                if (g == null) continue;
                g.setPos(gx + 0.5, gy, gz + 0.5);
                g.configureAsQuestGiver(givers[i][0], givers[i][1]);
                level.addFreshEntity(g);
            }
        }

        int desiredAdd = includeQuestGivers ? Math.min(20, 26 - nearby64) : Math.min(8, 28 - nearby64);
        for (int i = 0; i < desiredAdd; i++) {
            double ang = (Math.PI * 2.0 * i) / Math.max(1, desiredAdd) + level.random.nextDouble() * 0.45;
            double dist = 10.0 + level.random.nextDouble() * 16.0;
            int cx = (int) Math.round(around.x + Math.cos(ang) * dist);
            int cz = (int) Math.round(around.z + Math.sin(ang) * dist);
            if (!isWithinSafeCityBounds(cx, cz)) continue;
            level.getChunk(cx >> 4, cz >> 4);
            int cy = findSolidGroundY(level, cx, cz);
            if (cy < 0) continue;
            CityCivilianEntity civ = ModEntities.CITY_CIVILIAN.create(level, EntitySpawnReason.EVENT);
            if (civ == null) continue;
            civ.setPos(cx + 0.5, cy, cz + 0.5);
            level.addFreshEntity(civ);
        }
    }

    /**
     * Scans downward from y=120 to y=50 for a real solid block (!isAir && blocksMotion).
     * Returns y+1 (standing coordinate) or -999 if over void / no solid ground exists.
     */
    public static int findSolidGroundY(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
        for (int y = 120; y >= 50; y--) {
            bp.set(x, y, z);
            var state = level.getBlockState(bp);
            if (!state.isAir() && state.blocksMotion()) {
                return y + 1;
            }
        }
        return -999;
    }

    /** Returns true if there is a solid block within maxDrop blocks below startY. */
    public static boolean hasSolidGroundBelow(ServerLevel level, int x, int startY, int z, int maxDrop) {
        BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
        int top = Math.min(startY, level.getMaxY());
        int bot = Math.max(level.getMinY(), startY - maxDrop);
        for (int y = top; y >= bot; y--) {
            bp.set(x, y, z);
            var state = level.getBlockState(bp);
            if (!state.isAir() && state.blocksMotion()) {
                return true;
            }
        }
        return false;
    }

    public static boolean isWithinSafeCityBounds(double x, double z) {
        return Math.abs(x) <= SAFE_CITY_BOUND && Math.abs(z) <= SAFE_CITY_BOUND;
    }

    public static ReputationData data(ServerPlayer player) {
        return player.getAttachedOrCreate(DATA);
    }

    public static TerminalDef findTerminal(String id) {
        if (id == null) return null;
        for (TerminalDef t : TERMINALS) {
            if (t.id.equals(id)) return t;
        }
        return null;
    }

    public static void bindTerminal(String id, Vec3 pos) {
        if (findTerminal(id) != null && pos != null) {
            TERMINAL_POSITIONS.put(id, pos);
        }
    }

    public static Vec3 resolveTerminalPos(ServerLevel level, TerminalDef def) {
        Vec3 bound = TERMINAL_POSITIONS.get(def.id);
        if (bound != null) return bound;
        int x = def.defaultOffsetX;
        int z = def.defaultOffsetZ;
        if (!level.dimension().equals(OrbitalCitadelDimension.DIMENSION_KEY)) {
            BlockPos spawn = level.getLevelData().getRespawnData().pos();
            x = spawn.getX() + def.defaultOffsetX;
            z = spawn.getZ() + def.defaultOffsetZ;
        }
        level.getChunk(x >> 4, z >> 4);
        int y = findSolidGroundY(level, x, z);
        if (y < 0) y = NeoTokyoChunkGenerator.GROUND_Y + 1;
        return new Vec3(x + 0.5, y, z + 0.5);
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer sp = handler.getPlayer();
            NEXT_CRIME_TICK.put(sp.getUUID(), serverTick + 1200);
            ENFORCER_COOLDOWN.put(sp.getUUID(), 600);
            ARRIVAL_GRACE_UNTIL.put(sp.getUUID(), serverTick + 400);
            if (sp.level().dimension().equals(OrbitalCitadelDimension.DIMENSION_KEY)) {
                NeoTokyoStructures.ensureDistrictProps(sp.level());
                ensureLivingCivilians(sp.level(), sp.position(), true);
            }
            syncTo(sp);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUUID();
            ACTIVE_CRIMES.remove(id);
            NEXT_CRIME_TICK.remove(id);
            ENFORCER_COOLDOWN.remove(id);
            ALERT_TICKS.remove(id);
            ALERT_TEXT.remove(id);
            CIV_ATTACK_COOLDOWN.remove(id);
            ARRIVAL_GRACE_UNTIL.remove(id);
        });
        ServerTickEvents.END_SERVER_TICK.register(WorldEventManager::tickServer);
    }

    private static void tickServer(MinecraftServer server) {
        serverTick++;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive()) continue;
            UUID id = player.getUUID();
            ServerLevel level = player.level();
            boolean inNeoTokyo = level.dimension().equals(OrbitalCitadelDimension.DIMENSION_KEY);

            // Auto-populate living civilians inside Neo-Tokyo every 6s so streets are never empty!
            if (inNeoTokyo && serverTick % 120 == 0 && isWithinSafeCityBounds(player.getX(), player.getZ())) {
                NeoTokyoStructures.ensureDistrictProps(level);
                ensureLivingCivilians(level, player.position(), false);
            }

            int alertLeft = ALERT_TICKS.getOrDefault(id, 0);
            if (alertLeft > 0) {
                ALERT_TICKS.put(id, alertLeft - 1);
                if (alertLeft - 1 <= 0) ALERT_TEXT.remove(id);
            }

            boolean hasHeroKit = com.example.doomsday.power.PowerManager.data(player).active != null;
            boolean inGrace = serverTick < ARRIVAL_GRACE_UNTIL.getOrDefault(id, 0);

            // Active crime beacon ping & timeout cleanup
            ActiveCrime crime = ACTIVE_CRIMES.get(id);
            if (crime != null) {
                crime.ageTicks++;
                if (serverTick % 45 == 0) {
                    SpawnVfxS2C.broadcast(level, VfxType.BEACON_PING,
                            crime.pos, crime.pos.add(0, 56, 0),
                            0.42F, crime.accentArgb, 52, 0.0F, -1);
                }
                if (crime.ageTicks > 6000 || player.position().distanceToSqr(crime.pos) > 220.0 * 220.0) {
                    ACTIVE_CRIMES.remove(id);
                    NEXT_CRIME_TICK.put(id, serverTick + 1600);
                    syncTo(player);
                }
            } else if (hasHeroKit && !inGrace
                    && !MissionManager.hasActiveMission(player)
                    && !player.isSpectator()
                    && serverTick >= NEXT_CRIME_TICK.getOrDefault(id, serverTick + 1200)) {
                boolean safeZone = isWithinSafeCityBounds(player.getX(), player.getZ())
                        && findSolidGroundY(level, player.getBlockX(), player.getBlockZ()) >= 0
                        && (!player.getAbilities().flying
                            || hasSolidGroundBelow(level, player.getBlockX(), player.getBlockY(), player.getBlockZ(), 8));
                if (safeZone) {
                    String[] types = {"ambush", "drones", "shrine"};
                    spawnStreetCrime(player, types[level.random.nextInt(types.length)]);
                    NEXT_CRIME_TICK.put(id, serverTick + 2000 + level.random.nextInt(900));
                } else {
                    NEXT_CRIME_TICK.put(id, serverTick + 200);
                }
            }

            // Villain alignment reactivity: never ambush unequipped players or during arrival grace!
            ReputationData rd = data(player);
            if (hasHeroKit && !inGrace && rd.reputation <= -25 && !player.isCreative() && !player.isSpectator()
                    && isWithinSafeCityBounds(player.getX(), player.getZ())
                    && findSolidGroundY(level, player.getBlockX(), player.getBlockZ()) >= 0) {
                int cd = ENFORCER_COOLDOWN.getOrDefault(id, 600) - 1;
                if (cd <= 0) {
                    spawnEnforcerPatrol(level, player, rd.reputation <= -50 ? 3 : 2);
                    ENFORCER_COOLDOWN.put(id, rd.reputation <= -50 ? 1100 : 1600);
                } else {
                    ENFORCER_COOLDOWN.put(id, cd);
                }
            }

            // Lightweight ambient skyline traffic light streaks high above the city
            if (serverTick % 26 == 0 && (player.getId() + serverTick / 26) % 2 == 0) {
                spawnSkyTrafficStreak(level, player);
            }

            if (serverTick % 20 == 0) {
                syncTo(player);
            }
        }
    }

    private static void spawnSkyTrafficStreak(ServerLevel level, ServerPlayer player) {
        double angle = level.random.nextDouble() * Math.PI * 2.0;
        double dist = 28.0 + level.random.nextDouble() * 44.0;
        double y = player.getY() + 34.0 + level.random.nextDouble() * 34.0;
        double dirAng = angle + Math.PI * 0.5 + (level.random.nextDouble() - 0.5) * 0.4;
        Vec3 mid = new Vec3(player.getX() + Math.cos(angle) * dist, y, player.getZ() + Math.sin(angle) * dist);
        Vec3 dir = new Vec3(Math.cos(dirAng), 0.0, Math.sin(dirAng));
        Vec3 p1 = mid.subtract(dir.scale(48.0));
        Vec3 p2 = mid.add(dir.scale(48.0));
        int[] colors = {0xFF42E8FF, 0xFFFF7A36, 0xFFE6F4FF, 0xFFFF3666};
        int col = colors[level.random.nextInt(colors.length)];
        SpawnVfxS2C.broadcast(level, VfxType.SKY_TRAFFIC_STREAK, p1, p2, 0.24F, col, 64, 0.0F, -1);
    }

    public static boolean spawnStreetCrime(ServerPlayer player, String type) {
        ServerLevel level = player.level();
        // Search up to 12 candidate spots inside safe city bounds with real solid ground (y=120..50)
        int tx = 0, tz = 0, ty = -999;
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double dist = 36.0 + level.random.nextDouble() * 48.0;
            int candX = (int) Math.round(player.getX() + Math.cos(angle) * dist);
            int candZ = (int) Math.round(player.getZ() + Math.sin(angle) * dist);
            if (!isWithinSafeCityBounds(candX, candZ)) continue;
            level.getChunk(candX >> 4, candZ >> 4);
            int solidY = findSolidGroundY(level, candX, candZ);
            if (solidY >= 0) {
                tx = candX;
                tz = candZ;
                ty = solidY;
                break;
            }
        }
        if (ty < 0) {
            player.displayClientMessage(Component.literal("§7No solid city ground nearby for a street crime."), true);
            return false;
        }
        Vec3 pos = new Vec3(tx + 0.5, ty, tz + 0.5);
        String tag = "crime:" + player.getUUID() + ":" + serverTick;

        String title;
        int accent;
        int remaining = 0;

        switch (type) {
            case "drones" -> {
                title = "Rooftop Drone Strike";
                accent = 0xFF42E8FF;
                int targetCount = 3;
                Vec3 airPos = pos.add(0, 10.0, 0);
                for (int i = 0; i < targetCount; i++) {
                    DroneStrikerEntity drone = ModEntities.DRONE_STRIKER.create(level, EntitySpawnReason.EVENT);
                    if (drone == null) continue;
                    double a = (Math.PI * 2.0 * i) / targetCount;
                    int dx = (int) Math.round(pos.x + Math.cos(a) * 5.0);
                    int dz = (int) Math.round(pos.z + Math.sin(a) * 5.0);
                    int gy = findSolidGroundY(level, dx, dz);
                    if (gy < 0) gy = ty;
                    drone.setPos(dx + 0.5, gy + 9.0 + (i % 2) * 2.0, dz + 0.5);
                    drone.setMissionTag(tag);
                    level.addFreshEntity(drone);
                    remaining++;
                }
                pos = airPos;
            }
            case "shrine" -> {
                title = "Shrine Disturbance";
                accent = 0xFFFF2450;
                SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, pos, 7.5F, accent, 20, 0.35F);
                for (int i = 0; i < 2; i++) {
                    int bx = tx + (i == 0 ? -3 : 3);
                    int gy = findSolidGroundY(level, bx, tz);
                    if (gy < 0) continue;
                    DoombotEntity bot = ModEntities.DOOMBOT.create(level, EntitySpawnReason.EVENT);
                    if (bot != null) {
                        bot.setPos(bx + 0.5, gy, tz + 0.5);
                        bot.setCustomName(Component.literal("§cChaos Thrall"));
                        bot.setMissionTag(tag);
                        level.addFreshEntity(bot);
                        remaining++;
                    }
                }
                for (int i = 0; i < 2; i++) {
                    int bz = tz + (i == 0 ? -4 : 4);
                    int gy = findSolidGroundY(level, tx, bz);
                    if (gy < 0) gy = ty;
                    DroneStrikerEntity drone = ModEntities.DRONE_STRIKER.create(level, EntitySpawnReason.EVENT);
                    if (drone != null) {
                        drone.setPos(tx + 0.5, gy + 4.5, bz + 0.5);
                        drone.setCustomName(Component.literal("§cRift Wisp"));
                        drone.setMissionTag(tag);
                        level.addFreshEntity(drone);
                        remaining++;
                    }
                }
            }
            default -> {
                type = "ambush";
                title = "Shibuya Street Ambush";
                accent = 0xFFFF8830;
                for (int i = 0; i < 4; i++) {
                    double a = (Math.PI * 2.0 * i) / 4.0;
                    int bx = (int) Math.round(tx + Math.cos(a) * 4.0);
                    int bz = (int) Math.round(tz + Math.sin(a) * 4.0);
                    int gy = findSolidGroundY(level, bx, bz);
                    if (gy < 0) continue;
                    DoombotEntity bot = ModEntities.DOOMBOT.create(level, EntitySpawnReason.EVENT);
                    if (bot == null) continue;
                    bot.setPos(bx + 0.5, gy, bz + 0.5);
                    bot.setMissionTag(tag);
                    level.addFreshEntity(bot);
                    remaining++;
                }
                // Spawn a fleeing civilian on verified solid ground at the robbery site
                int cy = findSolidGroundY(level, tx + 1, tz + 1);
                if (cy >= 0) {
                    CityCivilianEntity civ = ModEntities.CITY_CIVILIAN.create(level, EntitySpawnReason.EVENT);
                    if (civ != null) {
                        civ.setPos(tx + 1.5, cy, tz + 1.5);
                        level.addFreshEntity(civ);
                    }
                }
            }
        }
        if (remaining <= 0) return false;

        ACTIVE_CRIMES.put(player.getUUID(), new ActiveCrime(player.getUUID(), tag, title, pos, accent, remaining));

        double distM = player.position().distanceTo(pos);
        String cardinal = cardinalFrom(player.position(), pos);
        String alert = String.format("ALERT: %s — %.0fm %s", title, distM, cardinal);
        ALERT_TEXT.put(player.getUUID(), alert);
        ALERT_TICKS.put(player.getUUID(), 120);

        SpawnVfxS2C.broadcast(level, VfxType.BEACON_PING, pos, pos.add(0, 56, 0), 0.45F, accent, 55, 0.0F, -1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.7F, 1.4F);
        player.sendSystemMessage(Component.literal("§e§l[" + alert + "]"));
        syncTo(player);
        return true;
    }

    private static void spawnEnforcerPatrol(ServerLevel level, ServerPlayer villain, int count) {
        for (int i = 0; i < count; i++) {
            DroneStrikerEntity enforcer = ModEntities.DRONE_STRIKER.create(level, EntitySpawnReason.EVENT);
            if (enforcer == null) continue;
            double a = (Math.PI * 2.0 * i) / count;
            Vec3 sp = villain.position().add(Math.cos(a) * 14.0, 6.0, Math.sin(a) * 14.0);
            enforcer.setPos(sp.x, sp.y, sp.z);
            enforcer.setCustomName(Component.literal("§c§lEnforcer Drone"));
            enforcer.setCustomNameVisible(true);
            level.addFreshEntity(enforcer);
            SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, sp, 3.0F, 0xFFFF3650, 12, 0.0F);
        }
        ALERT_TEXT.put(villain.getUUID(), "ALERT: Hero Enforcer Patrol Intercepting!");
        ALERT_TICKS.put(villain.getUUID(), 100);
        villain.sendSystemMessage(Component.literal("§c§l[PATROL]§r Enforcer Drones dispatched due to your low Reputation!"));
        syncTo(villain);
    }

    public static void onCrimeEnemyKilled(ServerLevel level, String missionTag, LivingEntity killed) {
        if (missionTag == null || !missionTag.startsWith("crime:")) return;
        UUID finished = null;
        for (ActiveCrime crime : ACTIVE_CRIMES.values()) {
            if (!crime.tag.equals(missionTag)) continue;
            crime.remaining = Math.max(0, crime.remaining - 1);
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(crime.playerId);
            if (sp == null) continue;
            if (crime.remaining <= 0) {
                finished = sp.getUUID();
                completeCrime(level, sp, crime);
            } else {
                sp.displayClientMessage(Component.literal("§e" + crime.title + " §7— " + crime.remaining + " hostiles left"), true);
            }
        }
        if (finished != null) {
            ACTIVE_CRIMES.remove(finished);
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(finished);
            if (sp != null) syncTo(sp);
        }
    }

    private static void completeCrime(ServerLevel level, ServerPlayer player, ActiveCrime crime) {
        ReputationData rd = data(player);
        rd.crimesStopped++;
        rd.addReputation(15);

        player.giveExperiencePoints(180);
        give(player, new ItemStack(Items.EMERALD, 5));
        if (level.random.nextBoolean()) {
            give(player, new ItemStack(Items.GOLDEN_APPLE, 1));
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.85F, 1.35F);
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, player.position().add(0, 1.0, 0),
                6.0F, 0xFF32FF72, 16, 0.25F);

        ALERT_TEXT.put(player.getUUID(), "CLEARED: " + crime.title + "  (+15 Rep)");
        ALERT_TICKS.put(player.getUUID(), 85);
        player.sendSystemMessage(Component.literal("§a§l[CRIME STOPPED]§r " + crime.title + " cleared! §a+15 Reputation §7(" + rd.rankName() + ")"));

        for (CityCivilianEntity civ : level.getEntitiesOfClass(CityCivilianEntity.class,
                new AABB(player.position(), player.position()).inflate(32.0))) {
            civ.cheer(level);
        }
    }

    public static void addReputation(ServerPlayer player, int delta, String reason) {
        ReputationData rd = data(player);
        String before = rd.rankName();
        rd.addReputation(delta);
        String after = rd.rankName();
        if (reason != null && !reason.isEmpty()) {
            String sign = delta >= 0 ? "§a+" : "§c";
            player.displayClientMessage(Component.literal(sign + delta + " Rep §7(" + reason + ")"), true);
        }
        if (!before.equals(after)) {
            player.sendSystemMessage(Component.literal("§6§l[REPUTATION RANK]§r You are now known as §f" + after + "§r!"));
        }
        syncTo(player);
    }

    public static void onCivilianAttacked(ServerPlayer attacker) {
        long now = attacker.level().getGameTime();
        long prev = CIV_ATTACK_COOLDOWN.getOrDefault(attacker.getUUID(), 0L);
        if (now - prev < 30L) return;
        CIV_ATTACK_COOLDOWN.put(attacker.getUUID(), now);
        addReputation(attacker, -12, "Attacked civilian");
    }

    public static boolean collectShard(ServerPlayer player, int shardId, Vec3 pos) {
        ReputationData rd = data(player);
        if (!rd.unlockShard(shardId)) return false;

        ServerLevel level = player.level();
        int count = rd.shardCount();
        rd.addReputation(5);
        player.giveExperiencePoints(120);
        give(player, new ItemStack(count % 4 == 0 ? Items.DIAMOND : Items.EMERALD, count % 4 == 0 ? 2 : 3));

        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.25F);
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.85F, 1.4F);
        SpawnVfxS2C.broadcastPoint(level, VfxType.IMPACT_SPARK_BURST, pos.add(0, 0.4, 0),
                2.8F, shardId % 2 == 0 ? 0xFFD25CFF : 0xFF42E8FF, 14, 0.15F);

        ALERT_TEXT.put(player.getUUID(), "DATA CORE COLLECTED: " + count + "/" + ReputationData.TOTAL_SHARDS);
        ALERT_TICKS.put(player.getUUID(), 80);
        player.sendSystemMessage(Component.literal("§d§l[COLLECTIBLE]§r Infinity Shard / Data Core §f" + count + "/" + ReputationData.TOTAL_SHARDS
                + " §7(Energy regen bonus active!)"));
        syncTo(player);
        return true;
    }

    /** Passive energy regen bonus based on collected shard count (0..3 extra bonus rate tiers). */
    public static int bonusEnergyRegen(ServerPlayer player) {
        int count = data(player).shardCount();
        if (count >= 12) return 2;
        if (count >= 4) return 1;
        return 0;
    }

    public static void interactTerminal(ServerPlayer player, String terminalId, Vec3 pos) {
        TerminalDef def = findTerminal(terminalId);
        if (def == null) def = TERMINALS.get(0);
        bindTerminal(def.id, pos);

        ReputationData rd = data(player);
        boolean newlyUnlocked = rd.unlockTerminal(def.bit);
        if (newlyUnlocked) {
            player.level().playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.35F);
            SpawnVfxS2C.broadcastPoint(player.level(), VfxType.KINETIC_RING, pos.add(0, 0.4, 0),
                    5.5F, def.accentArgb, 18, 0.2F);
            player.sendSystemMessage(Component.literal("§b§l[FAST TRAVEL]§r Unlocked §f" + def.name + "§r!"));
        }
        syncTo(player);
        openFastTravelFor(player, def.id);
    }

    public static void openFastTravelFor(ServerPlayer player, String currentId) {
        if (!ServerPlayNetworking.canSend(player, OpenFastTravelS2C.TYPE)) return;
        ServerLevel level = player.level();
        ReputationData rd = data(player);
        List<OpenFastTravelS2C.TerminalEntry> entries = new ArrayList<>(TERMINALS.size());
        for (TerminalDef def : TERMINALS) {
            Vec3 p = resolveTerminalPos(level, def);
            entries.add(new OpenFastTravelS2C.TerminalEntry(
                    def.id, def.bit, def.name, def.subtitle, p.x, p.y, p.z, def.accentArgb));
        }
        ServerPlayNetworking.send(player, new OpenFastTravelS2C(rd.unlockedTerminalsMask, currentId, entries));
    }

    public static void handleAction(ServerPlayer player, String action, String targetId) {
        if (!"fast_travel".equals(action)) return;
        TerminalDef def = findTerminal(targetId);
        if (def == null) return;
        ReputationData rd = data(player);
        if (!rd.hasTerminal(def.bit)) {
            player.displayClientMessage(Component.literal("§cDistrict terminal not unlocked yet!"), true);
            return;
        }
        Vec3 dest = resolveTerminalPos(player.level(), def);
        player.teleportTo(dest.x, dest.y + 0.5, dest.z);
        player.level().playSound(null, dest.x, dest.y, dest.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.25F);
        SpawnVfxS2C.broadcastPoint(player.level(), VfxType.KINETIC_RING, dest.add(0, 0.8, 0),
                4.2F, def.accentArgb, 16, 0.25F);
        player.displayClientMessage(Component.literal("§bArrived at §f" + def.name), true);
        syncTo(player);
    }

    /** Places all 4 district Fast-Travel terminals and scatters 16 glowing collectible shards. */
    public static int spawnOpenWorldSetup(ServerLevel level, Vec3 center) {
        int placed = 0;
        for (TerminalDef def : TERMINALS) {
            int tx = (int) Math.round(center.x + def.defaultOffsetX);
            int tz = (int) Math.round(center.z + def.defaultOffsetZ);
            if (level.dimension().equals(OrbitalCitadelDimension.DIMENSION_KEY)) {
                tx = def.defaultOffsetX;
                tz = def.defaultOffsetZ;
            }
            level.getChunk(tx >> 4, tz >> 4);
            int ty = findSolidGroundY(level, tx, tz);
            if (ty < 0) continue;
            Vec3 pos = new Vec3(tx + 0.5, ty, tz + 0.5);
            bindTerminal(def.id, pos);

            TransitTerminalEntity t = ModEntities.TRANSIT_TERMINAL.create(level, EntitySpawnReason.COMMAND);
            if (t != null) {
                t.setPos(pos.x, pos.y, pos.z);
                t.configureTerminal(def.id);
                level.addFreshEntity(t);
                placed++;
            }
        }
        // Scatter 16 Infinity Shards / Stark Data Cores across streets, rooftops & balconies
        for (int i = 0; i < ReputationData.TOTAL_SHARDS; i++) {
            double ang = (Math.PI * 2.0 * i) / ReputationData.TOTAL_SHARDS + 0.21;
            double radius = 22.0 + (i % 4) * 24.0;
            int sx = (int) Math.round(center.x + Math.cos(ang) * radius);
            int sz = (int) Math.round(center.z + Math.sin(ang) * radius);
            level.getChunk(sx >> 4, sz >> 4);
            int sy = findSolidGroundY(level, sx, sz);
            if (sy < 0) continue;
            // Put half slightly elevated for swinging/flying exploration!
            double yOff = (i % 3 == 0) ? 0.8 : (i % 3 == 1 ? 5.5 : 12.0);

            InfinityShardEntity shard = ModEntities.INFINITY_SHARD.create(level, EntitySpawnReason.COMMAND);
            if (shard != null) {
                shard.setPos(sx + 0.5, sy + yOff, sz + 0.5);
                shard.configureShard(i);
                level.addFreshEntity(shard);
                placed++;
            }
        }
        return placed;
    }

    public static void syncTo(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, SyncOpenWorldS2C.TYPE)) return;
        ServerLevel level = player.level();
        ReputationData rd = data(player);
        ActiveCrime crime = ACTIVE_CRIMES.get(player.getUUID());
        List<SyncOpenWorldS2C.TerminalMarker> markers = new ArrayList<>(TERMINALS.size());
        for (TerminalDef def : TERMINALS) {
            if (rd.hasTerminal(def.bit)) {
                Vec3 p = resolveTerminalPos(level, def);
                markers.add(new SyncOpenWorldS2C.TerminalMarker(
                        def.id, def.bit, def.name, p.x, p.y, p.z, def.accentArgb));
            }
        }
        ServerPlayNetworking.send(player, new SyncOpenWorldS2C(
                rd.reputation,
                rd.rankName(),
                rd.rankColorArgb(),
                rd.unlockedTerminalsMask,
                rd.collectedShardsMask,
                rd.crimesStopped,
                crime != null,
                crime != null ? crime.title : "",
                crime != null ? crime.pos.x : 0.0,
                crime != null ? crime.pos.y : 0.0,
                crime != null ? crime.pos.z : 0.0,
                crime != null ? crime.accentArgb : 0xFFFF8830,
                ALERT_TEXT.getOrDefault(player.getUUID(), ""),
                ALERT_TICKS.getOrDefault(player.getUUID(), 0),
                markers
        ));
    }

    private static String cardinalFrom(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        double deg = (Math.toDegrees(Math.atan2(-dx, dz)) + 360.0) % 360.0;
        String[] dirs = {"S", "SE", "E", "NE", "N", "NW", "W", "SW"};
        int idx = (int) Math.round(deg / 45.0) % 8;
        return dirs[idx];
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static final class ActiveCrime {
        final UUID playerId;
        final String tag;
        final String title;
        final Vec3 pos;
        final int accentArgb;
        int remaining;
        int ageTicks = 0;

        ActiveCrime(UUID playerId, String tag, String title, Vec3 pos, int accentArgb, int remaining) {
            this.playerId = playerId;
            this.tag = tag;
            this.title = title;
            this.pos = pos;
            this.accentArgb = accentArgb;
            this.remaining = remaining;
        }
    }
}
