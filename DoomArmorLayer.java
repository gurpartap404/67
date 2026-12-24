package com.example.doomsday.client;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renders the full-body Doctor Doom armor and emerald hooded cloak over any player wearing
 * the Latverian Mask (or the local player while the Doctor Doom kit is active).
 */
public class DoomArmorLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier DOOM_SKIN = DoomsdayHeroes.id("textures/entity/doom_skin.png");

    public DoomArmorLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                       AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible) return;

        boolean wearingMask = state.headEquipment.is(ModItems.LATVERIAN_MASK);
        boolean localDoomKit = Minecraft.getInstance().player != null
                && state.id == Minecraft.getInstance().player.getId()
                && DoomsdayHeroesClient.isDoomActive();

        if (!wearingMask && !localDoomKit) return;

        renderColoredCutoutModel(this.getParentModel(), DOOM_SKIN, poseStack, collector, lightCoords, state, -1, 1);
    }
}
