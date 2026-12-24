package com.example.doomsday.client;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.item.ModItems;
import com.example.doomsday.kit.DoomKit;
import com.example.doomsday.kit.HumanTorchKit;
import com.example.doomsday.kit.InvisibleWomanKit;
import com.example.doomsday.kit.MrFantasticKit;
import com.example.doomsday.kit.ThingKit;
import com.example.doomsday.kit.ThorKit;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

import java.util.Map;

/**
 * Renders the full-body superhero armor / skin overlay for whichever kit a player has active
 * (Thor, Doctor Doom, Mr. Fantastic, Human Torch, Invisible Woman, or The Thing).
 */
public class HeroArmorLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier DOOM_SKIN = DoomsdayHeroes.id("textures/entity/doom_skin.png");
    private static final Map<Identifier, Identifier> KIT_SKINS = Map.of(
            DoomKit.ID, DOOM_SKIN,
            ThorKit.ID, DoomsdayHeroes.id("textures/entity/thor_skin.png"),
            MrFantasticKit.ID, DoomsdayHeroes.id("textures/entity/mr_fantastic_skin.png"),
            HumanTorchKit.ID, DoomsdayHeroes.id("textures/entity/human_torch_skin.png"),
            InvisibleWomanKit.ID, DoomsdayHeroes.id("textures/entity/invisible_woman_skin.png"),
            ThingKit.ID, DoomsdayHeroes.id("textures/entity/the_thing_skin.png")
    );

    public HeroArmorLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                       AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible) return;

        Identifier activeKit = resolveActiveKit(state);
        Identifier skin = activeKit != null ? KIT_SKINS.get(activeKit) : null;
        if (skin == null && state.headEquipment.is(ModItems.LATVERIAN_MASK)) {
            skin = DOOM_SKIN;
        }
        if (skin == null) return;

        renderColoredCutoutModel(this.getParentModel(), skin, poseStack, collector, lightCoords, state, -1, 1);
    }

    private static Identifier resolveActiveKit(AvatarRenderState state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && state.id == mc.player.getId()) {
            Identifier local = DoomsdayHeroesClient.activeKit();
            if (local != null) return local;
        }
        return DoomsdayHeroesClient.remoteHeroSuit(state.id);
    }
}
