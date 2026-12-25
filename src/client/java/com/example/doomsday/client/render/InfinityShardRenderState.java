package com.example.doomsday.client.render;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public class InfinityShardRenderState extends EntityRenderState {
    public final ItemStackRenderState item = new ItemStackRenderState();
    public float spinDeg;
    public float bobY;
}
