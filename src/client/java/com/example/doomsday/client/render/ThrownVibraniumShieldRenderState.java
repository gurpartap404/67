package com.example.doomsday.client.render;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public class ThrownVibraniumShieldRenderState extends EntityRenderState {
    public final ItemStackRenderState item = new ItemStackRenderState();
    public float spinDeg;
}
