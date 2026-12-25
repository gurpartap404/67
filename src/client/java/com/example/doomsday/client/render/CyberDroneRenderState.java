package com.example.doomsday.client.render;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public class CyberDroneRenderState extends EntityRenderState {
    public final ItemStackRenderState chassis = new ItemStackRenderState();
    public final ItemStackRenderState coreEye = new ItemStackRenderState();
    public final ItemStackRenderState rotor = new ItemStackRenderState();
    public final ItemStackRenderState sidePod = new ItemStackRenderState();
    public float spinDeg;
    public float bodyYaw;
    public float bobY;
    public float scale;
}
