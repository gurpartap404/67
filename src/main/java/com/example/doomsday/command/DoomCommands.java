package com.example.doomsday.command;

import com.example.doomsday.entity.DoctorDoomBoss;
import com.example.doomsday.entity.ModEntities;
import com.example.doomsday.entity.ScarletWitchBoss;
import com.example.doomsday.mission.MissionManager;
import com.example.doomsday.world.OrbitalCitadelDimension;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * Registers /doom subcommands:
 *   /doom citadel                     — teleport to Orbital Citadel megacity
 *   /doom overworld                   — return to Overworld spawn
 *   /doom boss scarlet_witch          — spawn the Scarlet Witch boss
 *   /doom boss doctor_doom            — spawn the Doctor Doom boss
 *   /doom mission list                — list all 4 Story Mode missions
 *   /doom mission start <id>          — start a mission
 *   /doom mission abandon             — abandon active mission
 *   /doom mission setloc <id>         — bind mission arena to your current position
 *   /doom mission spawn_npcs [count]  — spawn living Neo-Tokyo civilians + Quest-Givers
 */
public final class DoomCommands {
    private DoomCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("doom")
                        .then(Commands.literal("citadel")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    return OrbitalCitadelDimension.teleportToCitadel(player) ? 1 : 0;
                                }))
                        .then(Commands.literal("japan")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    return OrbitalCitadelDimension.teleportToCitadel(player) ? 1 : 0;
                                }))
                        .then(Commands.literal("overworld")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    return OrbitalCitadelDimension.teleportToOverworld(player) ? 1 : 0;
                                }))
                        .then(Commands.literal("mission")
                                .then(Commands.literal("list")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            player.sendSystemMessage(Component.literal("§6§l=== Doomsday Story Missions ==="));
                                            for (MissionManager.MissionDef m : MissionManager.MISSIONS) {
                                                player.sendSystemMessage(Component.literal(
                                                        "§e" + m.id() + "§r — §f" + m.title() + " §7(" + m.location() + ")"));
                                            }
                                            player.sendSystemMessage(Component.literal("§7Press §eM§7 to open the Story Menu or run §e/doom mission start <id>"));
                                            return 1;
                                        }))
                                .then(Commands.literal("start")
                                        .then(Commands.argument("id", StringArgumentType.word())
                                                .suggests((ctx, builder) -> {
                                                    for (MissionManager.MissionDef m : MissionManager.MISSIONS) {
                                                        builder.suggest(m.id());
                                                    }
                                                    return builder.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    return MissionManager.startMission(player, id) ? 1 : 0;
                                                })))
                                .then(Commands.literal("abandon")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            MissionManager.abandonMission(player);
                                            return 1;
                                        }))
                                .then(Commands.literal("setloc")
                                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                        .then(Commands.argument("id", StringArgumentType.word())
                                                .suggests((ctx, builder) -> {
                                                    for (MissionManager.MissionDef m : MissionManager.MISSIONS) {
                                                        builder.suggest(m.id());
                                                    }
                                                    return builder.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    if (MissionManager.findDef(id) == null) {
                                                        player.sendSystemMessage(Component.literal("§cUnknown mission: " + id));
                                                        return 0;
                                                    }
                                                    MissionManager.bindLocation(id, player.position());
                                                    player.sendSystemMessage(Component.literal("§aBound §e" + id + "§a arena to your position!"));
                                                    return 1;
                                                })))
                                .then(Commands.literal("spawn_npcs")
                                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            int n = MissionManager.spawnCityCrowd(player.level(), player.position(), 8);
                                            player.sendSystemMessage(Component.literal("§aSpawned §e" + n + "§a living civilians & quest-givers!"));
                                            return n;
                                        })
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 32))
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    int count = IntegerArgumentType.getInteger(ctx, "count");
                                                    int n = MissionManager.spawnCityCrowd(player.level(), player.position(), count);
                                                    player.sendSystemMessage(Component.literal("§aSpawned §e" + n + "§a living civilians & quest-givers!"));
                                                    return n;
                                                }))))
                        .then(Commands.literal("boss")
                                .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                .then(Commands.literal("scarlet_witch")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            ServerLevel level = player.level();
                                            Vec3 pos = player.position().add(player.getLookAngle().scale(6.0)).add(0, 1.5, 0);
                                            ScarletWitchBoss boss = ModEntities.SCARLET_WITCH_BOSS.create(level, EntitySpawnReason.COMMAND);
                                            if (boss == null) return 0;
                                            boss.setPos(pos.x, pos.y, pos.z);
                                            boss.setYRot(player.getYRot() + 180.0F);
                                            level.addFreshEntity(boss);
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.translatable("message.doomsdayheroes.boss_spawned"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("doctor_doom")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            ServerLevel level = player.level();
                                            Vec3 pos = player.position().add(player.getLookAngle().scale(6.0)).add(0, 1.5, 0);
                                            DoctorDoomBoss boss = ModEntities.DOCTOR_DOOM_BOSS.create(level, EntitySpawnReason.COMMAND);
                                            if (boss == null) return 0;
                                            boss.setPos(pos.x, pos.y, pos.z);
                                            boss.setYRot(player.getYRot() + 180.0F);
                                            level.addFreshEntity(boss);
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.translatable("message.doomsdayheroes.doom_boss_spawned"), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("world")
                                .then(Commands.literal("setup")
                                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            com.example.doomsday.world.NeoTokyoStructures.resetSessionCache();
                                            com.example.doomsday.world.NeoTokyoStructures.ensureDistrictProps(player.level());
                                            int n = com.example.doomsday.world.WorldEventManager.spawnOpenWorldSetup(
                                                    player.level(), player.position());
                                            com.example.doomsday.world.WorldEventManager.ensureLivingCivilians(
                                                    player.level(), player.position(), true);
                                            player.sendSystemMessage(Component.literal("§b§l[NEO-TOKYO]§r Placed .nbt street structures, §e" + n
                                                    + "§r Terminals & Shards, and living civilians!"));
                                            return n;
                                        }))
                                .then(Commands.literal("crime")
                                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            String[] types = {"ambush", "drones", "shrine"};
                                            String pick = types[player.level().random.nextInt(types.length)];
                                            return com.example.doomsday.world.WorldEventManager.spawnStreetCrime(player, pick) ? 1 : 0;
                                        })
                                        .then(Commands.argument("type", StringArgumentType.word())
                                                .suggests((ctx, builder) -> {
                                                    builder.suggest("ambush");
                                                    builder.suggest("drones");
                                                    builder.suggest("shrine");
                                                    return builder.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    String type = StringArgumentType.getString(ctx, "type");
                                                    return com.example.doomsday.world.WorldEventManager.spawnStreetCrime(player, type) ? 1 : 0;
                                                })))
                                .then(Commands.literal("rep")
                                        .then(Commands.literal("get")
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    var rd = com.example.doomsday.world.WorldEventManager.data(player);
                                                    player.sendSystemMessage(Component.literal("§eReputation: §f" + rd.reputation
                                                            + " §7(" + rd.rankName() + ")  •  Shards: " + rd.shardCount() + "/16  •  Crimes: " + rd.crimesStopped));
                                                    return 1;
                                                }))
                                        .then(Commands.literal("add")
                                                .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(-200, 200))
                                                        .executes(ctx -> {
                                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                                            com.example.doomsday.world.WorldEventManager.addReputation(player, amount, "Command");
                                                            return 1;
                                                        }))))
                                .then(Commands.literal("terminal")
                                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                        .then(Commands.argument("id", StringArgumentType.word())
                                                .suggests((ctx, builder) -> {
                                                    for (var t : com.example.doomsday.world.WorldEventManager.TERMINALS) {
                                                        builder.suggest(t.id());
                                                    }
                                                    return builder.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    if (com.example.doomsday.world.WorldEventManager.findTerminal(id) == null) {
                                                        player.sendSystemMessage(Component.literal("§cUnknown terminal: " + id));
                                                        return 0;
                                                    }
                                                    com.example.doomsday.world.WorldEventManager.bindTerminal(id, player.position());
                                                    com.example.doomsday.world.WorldEventManager.interactTerminal(player, id, player.position());
                                                    return 1;
                                                }))))));
    }
}
