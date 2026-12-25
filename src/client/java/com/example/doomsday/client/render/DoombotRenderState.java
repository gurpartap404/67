package com.example.doomsday.client.render;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public class DoombotRenderState extends EntityRenderState {
    public final ItemStackRenderState armor = new ItemStackRenderState();
    public final ItemStackRenderState cloak = new ItemStackRenderState();
    public final ItemStackRenderState visor = new ItemStackRenderState();
    public float bodyYaw;
    public float swingDeg;
    public float scale;
    public boolean isCaptain;
}
