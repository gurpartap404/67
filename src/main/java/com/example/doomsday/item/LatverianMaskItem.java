package com.example.doomsday.item;

import com.example.doomsday.power.HeroKit;
import com.example.doomsday.power.KitRegistry;
import com.example.doomsday.power.PowerData;
import com.example.doomsday.power.PowerManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class LatverianMaskItem extends ArtifactItem {
    public LatverianMaskItem(Properties properties) {
        // Never consume the mask on use; it doubles as a wearable helmet
        super(properties, false);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HeroKit kit = KitRegistry.get(stack.get(ModItems.KIT));
        if (kit == null) return InteractionResult.PASS;

        if (player instanceof ServerPlayer serverPlayer) {
            PowerData data = PowerManager.data(serverPlayer);
            boolean shouldUnlockOrEquip = !kit.id().equals(data.active) || !data.unlocked.contains(kit.id());
            if (shouldUnlockOrEquip) {
                PowerManager.unlock(serverPlayer, kit);
                onUnlocked(serverPlayer, kit);
            }

            // Equip directly into the HEAD slot (swapping any currently worn helmet cleanly)
            ItemStack currentHead = serverPlayer.getItemBySlot(EquipmentSlot.HEAD);
            if (!currentHead.is(this)) {
                ItemStack maskCopy = stack.copy();
                ItemStack previousHead = currentHead.copy();
                serverPlayer.setItemSlot(EquipmentSlot.HEAD, maskCopy);
                serverPlayer.setItemInHand(hand, previousHead);
                serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                        SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
                PowerManager.syncDoomArmor(serverPlayer);
                PowerManager.syncFlightFor(serverPlayer, true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onUnlocked(ServerPlayer player, HeroKit kit) {
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                player.getX(), player.getY() + 1.1, player.getZ(),
                26, 0.65, 0.85, 0.65, 0.16);
        level.sendParticles(ParticleTypes.WITCH,
                player.getX(), player.getY() + 1.0, player.getZ(),
                18, 0.5, 0.7, 0.5, 0.12);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 0.8F, 0.95F);
    }
}
