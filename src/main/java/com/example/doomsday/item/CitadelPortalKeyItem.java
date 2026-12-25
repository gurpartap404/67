package com.example.doomsday.item;

import com.example.doomsday.world.OrbitalCitadelDimension;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Non-consumed key item that teleports the player between the Overworld and the Orbital Citadel megacity.
 */
public class CitadelPortalKeyItem extends Item {
    public CitadelPortalKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (level.dimension().equals(OrbitalCitadelDimension.DIMENSION_KEY)) {
                OrbitalCitadelDimension.teleportToOverworld(sp);
            } else {
                OrbitalCitadelDimension.teleportToCitadel(sp);
            }
            sp.getCooldowns().addCooldown(player.getItemInHand(hand), 40);
        }
        return InteractionResult.SUCCESS;
    }
}
