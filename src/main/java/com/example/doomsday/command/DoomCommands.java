package com.example.doomsday.command;

import com.example.doomsday.entity.ModEntities;
import com.example.doomsday.entity.ScarletWitchBoss;
import com.example.doomsday.world.OrbitalCitadelDimension;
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
 *   /doom citadel            — teleport to Orbital Citadel megacity
 *   /doom overworld          — return to Overworld spawn
 *   /doom boss scarlet_witch — spawn the Scarlet Witch boss in front of the caller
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
                        .then(Commands.literal("overworld")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    return OrbitalCitadelDimension.teleportToOverworld(player) ? 1 : 0;
                                }))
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
                                        })))));
    }
}
