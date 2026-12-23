package com.example.doomsday.item;

import com.example.doomsday.power.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ArtifactItem extends Item {
    public ArtifactItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HeroKit kit = KitRegistry.get(stack.get(ModItems.KIT));
        if (kit == null) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            PowerManager.unlock(serverPlayer, kit);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}
