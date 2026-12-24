package com.example.doomsday.item;

import com.example.doomsday.entity.ThrownVibraniumShield;
import com.example.doomsday.power.HeroKit;
import com.example.doomsday.power.KitRegistry;
import com.example.doomsday.power.PowerData;
import com.example.doomsday.power.PowerManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Captain America's non-consumable Vibranium Shield.
 * Right-click throws a fast ricocheting projectile toward the crosshair that bounces off
 * walls and chains between up to 5 enemies before flying smoothly back to hand.
 */
public class VibraniumShieldItem extends ArtifactItem {
    private static final int THROW_COOLDOWN_TICKS = 16;

    public VibraniumShieldItem(Properties properties) {
        super(properties, false);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HeroKit kit = KitRegistry.get(stack.get(ModItems.KIT));
        if (player instanceof ServerPlayer serverPlayer) {
            if (kit != null) {
                PowerData data = PowerManager.data(serverPlayer);
                if (!kit.id().equals(data.active) || !data.unlocked.contains(kit.id())) {
                    PowerManager.unlock(serverPlayer, kit);
                }
            }
            if (!serverPlayer.getCooldowns().isOnCooldown(stack)) {
                ThrownVibraniumShield.launchFrom(serverPlayer, stack);
                serverPlayer.getCooldowns().addCooldown(stack, THROW_COOLDOWN_TICKS);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
