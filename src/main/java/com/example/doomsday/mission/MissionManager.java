package com.example.doomsday.mission;

import com.example.doomsday.entity.CityCivilianEntity;
import com.example.doomsday.entity.DoctorDoomBoss;
import com.example.doomsday.entity.DoombotEntity;
import com.example.doomsday.entity.DroneStrikerEntity;
import com.example.doomsday.entity.ModEntities;
import com.example.doomsday.entity.ScarletWitchBoss;
import com.example.doomsday.item.ModItems;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.SyncMissionS2C;
import com.example.doomsday.network.VfxType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Unstable SMP Story Mode–style Mission Manager.
 * Manages all 4 story missions, wave progression, boss phases, Story Mode title banners,
 * civilian cheers, reward chests, custom arena landmark bindings, and live client HUD sync.
 */
public final class MissionManager {
    public record MissionDef(String id, int bit, String title, String location, String recommended, int accentArgb) {}

    public static final List<MissionDef> MISSIONS = List.of(
            new MissionDef("shrine_chaos", 1, "Chaos at the Shrine", "Kyoto Temple Courtyard", "Scarlet Witch / Doom / Thor", 0xFFFF2450),
            new MissionDef("neon_ambush", 2, "Neon Crossing Ambush", "Shibuya Neon Plaza", "Spider-Man / Captain America", 0xFF3DA5FF),
            new MissionDef("skyline_strike", 4, "Skyline Strike", "Tokyo Tower Spire", "Iron Man / Thor / Human Torch", 0xFF42E8FF),
            new MissionDef("doomsday_protocol", 8, "Doomsday Protocol", "Central Tower Arena", "All Heroes (Grand Finale)", 0xFF32FF72)
    );

    private static final Map<UUID, ActiveMission> ACTIVE = new HashMap<>();
    private static final Map<UUID, Integer> COMPLETED_MASK = new HashMap<>();
    private static final Map<String, Vec3> BOUND_LOCATIONS = new HashMap<>();

    private MissionManager() {}

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                syncTo(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                ACTIVE.remove(handler.getPlayer().getUUID()));
    }

    public static boolean hasActiveMission(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static MissionDef findDef(String id) {
        for (MissionDef m : MISSIONS) {
            if (m.id.equals(id)) return m;
        }
        return null;
    }

    public static void bindLocation(String missionId, Vec3 pos) {
        BOUND_LOCATIONS.put(missionId, pos);
    }

    public static void handleAction(ServerPlayer player, String action, String missionId) {
        switch (action) {
            case "start" -> startMission(player, missionId);
            case "abandon" -> abandonMission(player);
            case "teleport" -> teleportToMission(player, missionId);
            default -> {}
        }
    }

    public static boolean teleportToMission(ServerPlayer player, String missionId) {
        Vec3 pos = BOUND_LOCATIONS.get(missionId);
        if (pos == null) {
            player.displayClientMessage(Component.literal("§7No landmark set for §e" + missionId + "§7 — fight right here or run §e/doom mission setloc " + missionId), true);
            return false;
        }
        player.teleportTo(pos.x, pos.y + 0.5, pos.z);
        player.displayClientMessage(Component.literal("§bDeployed to §e" + missionId), true);
        return true;
    }

    public static boolean startMission(ServerPlayer player, String missionId) {
        MissionDef def = findDef(missionId);
        if (def == null) {
            player.sendSystemMessage(Component.literal("§cUnknown mission: " + missionId));
            return false;
        }
        ServerLevel level = player.level();
        Vec3 anchor = BOUND_LOCATIONS.getOrDefault(missionId, player.position());
        if (BOUND_LOCATIONS.containsKey(missionId) && player.position().distanceTo(anchor) > 48.0) {
            player.teleportTo(anchor.x, anchor.y + 0.5, anchor.z);
        }

        String tag = player.getUUID() + ":" + missionId;
        ActiveMission m = new ActiveMission(player.getUUID(), def, anchor, tag);
        ACTIVE.put(player.getUUID(), m);

        // Story Mode title banner
        sendTitle(player, "§l" + def.title.toUpperCase(), "§7" + def.location + "  •  Recommended: " + def.recommended, 10, 55, 16);
        level.playSound(null, anchor.x, anchor.y, anchor.z,
                SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.75F, 0.9F);

        switch (missionId) {
            case "shrine_chaos" -> beginShrineChaos(level, player, m);
            case "neon_ambush" -> beginNeonAmbushWave(level, player, m, 1);
            case "skyline_strike" -> beginSkylineStrikeWave(level, player, m, 1);
            case "doomsday_protocol" -> beginDoomsdayProtocol(level, player, m);
        }

        syncTo(player);
        return true;
    }

    public static void abandonMission(ServerPlayer player) {
        ActiveMission removed = ACTIVE.remove(player.getUUID());
        if (removed != null) {
            sendTitle(player, "§cMISSION ABANDONED", "§7" + removed.def.title, 6, 36, 12);
            syncTo(player);
        }
    }

    private static void beginShrineChaos(ServerLevel level, ServerPlayer player, ActiveMission m) {
        m.objective = "Defeat Scarlet Witch";
        m.wave = 1;
        m.maxWaves = 1;
        m.phase = 1;
        m.progress = 0;
        m.goal = 1;

        level.setDayTime(18000L); // Dramatic dark sky over the shrine
        Vec3 spawn = m.anchor.add(0, 2.5, -10);
        SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, spawn.add(0, 34, 0), spawn, 0.42F, 0xFFFF1845, 18, 0.8F, -1);
        SpawnVfxS2C.broadcastPoint(level, VfxType.SOLAR_BLAST, spawn, 10.0F, 0xFFFF1845, 18, 0.9F);

        ScarletWitchBoss boss = ModEntities.SCARLET_WITCH_BOSS.create(level, EntitySpawnReason.EVENT);
        if (boss != null) {
            boss.setPos(spawn.x, spawn.y, spawn.z);
            boss.setMissionTag(m.tag);
            level.addFreshEntity(boss);
        }
        player.sendSystemMessage(Component.literal("§c§l[Scarlet Witch]§r This shrine bows to Chaos now!"));
    }

    private static void beginNeonAmbushWave(ServerLevel level, ServerPlayer player, ActiveMission m, int wave) {
        m.wave = wave;
        m.maxWaves = 3;
        m.phase = wave;
        m.progress = 0;

        int botCount = wave == 1 ? 4 : (wave == 2 ? 5 : 4);
        boolean spawnCaptain = (wave == 3);
        m.goal = botCount + (spawnCaptain ? 1 : 0);
        m.objective = spawnCaptain ? "Defeat Wave 3 + Doombot Captain" : "Repel Doombots (Wave " + wave + "/3)";

        for (int i = 0; i < botCount; i++) {
            DoombotEntity bot = ModEntities.DOOMBOT.create(level, EntitySpawnReason.EVENT);
            if (bot == null) continue;
            double ang = (Math.PI * 2.0 * i) / botCount;
            Vec3 sp = m.anchor.add(Math.cos(ang) * 11.0, 0.5, Math.sin(ang) * 11.0);
            bot.setPos(sp.x, sp.y, sp.z);
            bot.setMissionTag(m.tag);
            level.addFreshEntity(bot);
            SpawnVfxS2C.broadcastPoint(level, VfxType.GREEN_SHOCKWAVE, sp, 2.4F, 0xFF32FF72, 10, 0.0F);
        }
        if (spawnCaptain) {
            DoombotEntity cap = ModEntities.DOOMBOT.create(level, EntitySpawnReason.EVENT);
            if (cap != null) {
                cap.setPos(m.anchor.x, m.anchor.y + 0.5, m.anchor.z - 12.0);
                cap.promoteToCaptain("Doombot Captain", 150.0);
                cap.setMissionTag(m.tag);
                level.addFreshEntity(cap);
                player.sendSystemMessage(Component.literal("§a§l[Doombot Captain]§r Shibuya belongs to Latveria!"));
            }
        }
        sendTitle(player, "§bWAVE " + wave + " / 3", "§7" + m.objective, 6, 36, 12);
        syncTo(player);
    }

    private static void beginSkylineStrikeWave(ServerLevel level, ServerPlayer player, ActiveMission m, int wave) {
        m.wave = wave;
        m.maxWaves = 2;
        m.phase = wave;
        m.progress = 0;

        int count = wave == 1 ? 4 : 3;
        boolean spawnPrime = (wave == 2);
        m.goal = count + (spawnPrime ? 1 : 0);
        m.objective = spawnPrime ? "Destroy Drones + Doombot Prime" : "Clear Aerial Drone Strikers";

        for (int i = 0; i < count; i++) {
            DroneStrikerEntity drone = ModEntities.DRONE_STRIKER.create(level, EntitySpawnReason.EVENT);
            if (drone == null) continue;
            double ang = (Math.PI * 2.0 * i) / count;
            Vec3 sp = m.anchor.add(Math.cos(ang) * 12.0, 6.0, Math.sin(ang) * 12.0);
            drone.setPos(sp.x, sp.y, sp.z);
            drone.setMissionTag(m.tag);
            level.addFreshEntity(drone);
            SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, sp, 3.0F, 0xFF42E8FF, 10, 0.0F);
        }
        if (spawnPrime) {
            DroneStrikerEntity prime = ModEntities.DRONE_STRIKER.create(level, EntitySpawnReason.EVENT);
            if (prime != null) {
                prime.setPos(m.anchor.x, m.anchor.y + 8.0, m.anchor.z - 12.0);
                prime.promoteToPrime("Doombot Prime", 190.0);
                prime.setMissionTag(m.tag);
                level.addFreshEntity(prime);
                player.sendSystemMessage(Component.literal("§b§l[Doombot Prime]§r Aerial lockdown engaged."));
            }
        }
        sendTitle(player, "§bSKYLINE PHASE " + wave, "§7" + m.objective, 6, 36, 12);
        syncTo(player);
    }

    private static void beginDoomsdayProtocol(ServerLevel level, ServerPlayer player, ActiveMission m) {
        m.objective = "Defeat Doctor Doom";
        m.wave = 1;
        m.maxWaves = 1;
        m.phase = 1;
        m.progress = 0;
        m.goal = 1;

        Vec3 spawn = m.anchor.add(0, 2.0, -12);
        for (int i = 0; i < 6; i++) {
            double ang = (Math.PI * 2.0 * i) / 6.0;
            Vec3 g = spawn.add(Math.cos(ang) * 8.0, 0, Math.sin(ang) * 8.0);
            SpawnVfxS2C.broadcast(level, VfxType.LIGHTNING_BOLT, g.add(0, 32, 0), g, 0.42F, 0xFF2EFF70, 18, 0.9F, -1);
        }
        SpawnVfxS2C.broadcastPoint(level, VfxType.GREEN_SHOCKWAVE, spawn, 14.0F, 0xFF2EFF70, 24, 1.1F);

        DoctorDoomBoss boss = ModEntities.DOCTOR_DOOM_BOSS.create(level, EntitySpawnReason.EVENT);
        if (boss != null) {
            boss.setPos(spawn.x, spawn.y, spawn.z);
            boss.setMissionTag(m.tag);
            level.addFreshEntity(boss);
        }
        player.sendSystemMessage(Component.literal("§a§l[Doctor Doom]§r Witness the end of Neo-Tokyo... DOOMSDAY PROTOCOL!"));
    }

    public static void onBossPhaseChange(ServerLevel level, String missionTag, int phase, String title, String subtitle) {
        if (missionTag == null || missionTag.isEmpty()) return;
        for (ActiveMission m : ACTIVE.values()) {
            if (!m.tag.equals(missionTag)) continue;
            m.phase = phase;
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(m.playerId);
            if (sp != null) {
                sendTitle(sp, "§e§l" + title, "§f" + subtitle, 8, 45, 14);
                syncTo(sp);
            }
        }
    }

    public static void onMissionEnemyKilled(ServerLevel level, String missionTag, LivingEntity killed) {
        UUID finishedPlayer = null;
        for (ActiveMission m : ACTIVE.values()) {
            if (!m.tag.equals(missionTag)) continue;
            m.progress = Math.min(m.goal, m.progress + 1);
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(m.playerId);
            if (sp == null) continue;

            if (m.progress >= m.goal) {
                if ("neon_ambush".equals(m.def.id) && m.wave < 3) {
                    beginNeonAmbushWave(level, sp, m, m.wave + 1);
                    return;
                }
                if ("skyline_strike".equals(m.def.id) && m.wave < 2) {
                    beginSkylineStrikeWave(level, sp, m, m.wave + 1);
                    return;
                }
                finishedPlayer = sp.getUUID();
                completeMission(level, sp, m);
            } else {
                syncTo(sp);
            }
        }
        if (finishedPlayer != null) {
            ACTIVE.remove(finishedPlayer);
        }
    }

    private static void completeMission(ServerLevel level, ServerPlayer player, ActiveMission m) {
        int mask = COMPLETED_MASK.getOrDefault(player.getUUID(), 0) | m.def.bit;
        COMPLETED_MASK.put(player.getUUID(), mask);

        sendTitle(player, "§a§lVICTORY!", "§f" + m.def.title + " Complete", 10, 65, 20);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        SpawnVfxS2C.broadcastPoint(level, VfxType.KINETIC_RING, player.position().add(0, 1.0, 0),
                10.0F, m.def.accentArgb, 22, 0.4F);

        // Rewards
        switch (m.def.id) {
            case "shrine_chaos" -> {
                player.giveExperiencePoints(450);
                give(player, new ItemStack(Items.DIAMOND, 6));
                give(player, new ItemStack(Items.EMERALD, 12));
                give(player, new ItemStack(ModItems.CHAOS_PRISM));
            }
            case "neon_ambush" -> {
                player.giveExperiencePoints(380);
                give(player, new ItemStack(Items.EMERALD, 16));
                give(player, new ItemStack(Items.GOLD_INGOT, 12));
                give(player, new ItemStack(ModItems.WEB_SHOOTER_CORE));
            }
            case "skyline_strike" -> {
                player.giveExperiencePoints(520);
                give(player, new ItemStack(Items.DIAMOND, 8));
                give(player, new ItemStack(ModItems.NANOTECH_NODE));
            }
            case "doomsday_protocol" -> {
                player.giveExperiencePoints(1200);
                spawnGrandVictoryChest(level, player.blockPosition().offset(0, 0, -2));
                player.sendSystemMessage(Component.literal("§6§l[HERO VICTORY]§r A Grand Finale Reward Chest has appeared!"));
            }
        }
        com.example.doomsday.world.WorldEventManager.addReputation(
                player, "doomsday_protocol".equals(m.def.id) ? 50 : 25, "Mission cleared");

        // Nearby civilians cheer!
        for (CityCivilianEntity civ : level.getEntitiesOfClass(CityCivilianEntity.class,
                new AABB(player.position(), player.position()).inflate(42.0))) {
            civ.cheer(level);
        }

        // Sync inactive state directly
        if (ServerPlayNetworking.canSend(player, SyncMissionS2C.TYPE)) {
            ServerPlayNetworking.send(player, SyncMissionS2C.inactive(mask));
        }
    }

    private static void spawnGrandVictoryChest(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.NETHERITE_INGOT, 4));
            chest.setItem(1, new ItemStack(Items.DIAMOND, 24));
            chest.setItem(2, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 4));
            chest.setItem(3, new ItemStack(Items.EMERALD_BLOCK, 8));
            chest.setItem(4, new ItemStack(ModItems.CITADEL_PORTAL_KEY));
            chest.setItem(5, new ItemStack(ModItems.STORMBREAKER_SHARD));
            chest.setChanged();
        }
    }

    public static int spawnCityCrowd(ServerLevel level, Vec3 center, int count) {
        int spawned = 0;
        // 3 named Quest-Givers for immediate Story Mode interaction
        String[][] givers = {
                {"Shrine Keeper Akira", "shrine_chaos"},
                {"Officer Takahashi", "neon_ambush"},
                {"Engineer Sato", "skyline_strike"}
        };
        for (int i = 0; i < givers.length; i++) {
            CityCivilianEntity g = ModEntities.CITY_CIVILIAN.create(level, EntitySpawnReason.COMMAND);
            if (g == null) continue;
            double ang = (Math.PI * 2.0 * i) / givers.length;
            g.setPos(center.x + Math.cos(ang) * 4.5, center.y + 0.2, center.z + Math.sin(ang) * 4.5);
            g.configureAsQuestGiver(givers[i][0], givers[i][1]);
            level.addFreshEntity(g);
            spawned++;
        }
        for (int i = 0; i < count; i++) {
            CityCivilianEntity c = ModEntities.CITY_CIVILIAN.create(level, EntitySpawnReason.COMMAND);
            if (c == null) continue;
            double ang = (Math.PI * 2.0 * i) / Math.max(1, count);
            double r = 6.0 + (i % 3) * 3.5;
            c.setPos(center.x + Math.cos(ang) * r, center.y + 0.2, center.z + Math.sin(ang) * r);
            level.addFreshEntity(c);
            spawned++;
        }
        return spawned;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static void sendTitle(ServerPlayer player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
    }

    public static void syncTo(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, SyncMissionS2C.TYPE)) return;
        int mask = COMPLETED_MASK.getOrDefault(player.getUUID(), 0);
        ActiveMission m = ACTIVE.get(player.getUUID());
        if (m == null) {
            ServerPlayNetworking.send(player, SyncMissionS2C.inactive(mask));
        } else {
            ServerPlayNetworking.send(player, new SyncMissionS2C(
                    true, m.def.id, m.def.title, m.objective,
                    m.anchor.x, m.anchor.y, m.anchor.z,
                    m.progress, m.goal, m.wave, m.maxWaves, m.phase,
                    m.def.accentArgb, mask));
        }
    }

    private static final class ActiveMission {
        final UUID playerId;
        final MissionDef def;
        final Vec3 anchor;
        final String tag;
        String objective = "";
        int progress = 0;
        int goal = 1;
        int wave = 1;
        int maxWaves = 1;
        int phase = 1;

        ActiveMission(UUID playerId, MissionDef def, Vec3 anchor, String tag) {
            this.playerId = playerId;
            this.def = def;
            this.anchor = anchor;
            this.tag = tag;
        }
    }
}
