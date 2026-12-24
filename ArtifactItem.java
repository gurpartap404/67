package com.example.doomsday.item;

import com.example.doomsday.power.HeroKit;
import com.example.doomsday.power.KitRegistry;
import com.example.doomsday.power.PowerManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ArtifactItem extends Item {
    private final boolean consumeOnUse;

    public ArtifactItem(Properties properties) {
        this(properties, true);
    }

    public ArtifactItem(Properties properties, boolean consumeOnUse) {
        super(properties);
        this.consumeOnUse = consumeOnUse;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HeroKit kit = KitRegistry.get(stack.get(ModItems.KIT));
        if (kit == null) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            PowerManager.unlock(serverPlayer, kit);
            onUnlocked(serverPlayer, kit);
            if (consumeOnUse) {
                stack.consume(1, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    protected void onUnlocked(ServerPlayer player, HeroKit kit) {}
}
