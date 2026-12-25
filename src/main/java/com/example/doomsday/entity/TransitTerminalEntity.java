package com.example.doomsday.entity;

import com.example.doomsday.world.WorldEventManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Interactive District Fast-Travel / Transit Terminal.
 * Right-clicking unlocks the district and opens the Fisk-style Quick-Travel UI.
 */
public class TransitTerminalEntity extends Villager {
    private String terminalId = "shibuya";
    private boolean initializedFromName = false;

    public TransitTerminalEntity(EntityType<? extends Villager> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setNoAi(true);
        this.setInvulnerable(true);
        this.setSilent(true);
        this.setCustomNameVisible(true);
        this.setCustomName(Component.literal("§b[Fast Travel] §fShibuya Neon Crossing"));
    }

    public static AttributeSupplier.Builder createTerminalAttributes() {
        return Villager.createAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public void configureTerminal(String id) {
        WorldEventManager.TerminalDef def = WorldEventManager.findTerminal(id);
        this.terminalId = def != null ? def.id() : "shibuya";
        String label = def != null ? def.name() : "Shibuya Neon Crossing";
        this.setCustomName(Component.literal("§b[Fast Travel] §f" + label));
        this.setCustomNameVisible(true);
        this.initializedFromName = true;
    }

    public String getTerminalId() {
        ensureTerminalId();
        return terminalId;
    }

    private void ensureTerminalId() {
        if (initializedFromName) return;
        initializedFromName = true;
        Component name = this.getCustomName();
        if (name != null) {
            String raw = name.getString();
            for (WorldEventManager.TerminalDef def : WorldEventManager.TERMINALS) {
                if (raw.contains(def.name())) {
                    this.terminalId = def.id();
                    break;
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            ensureTerminalId();
            if (this.tickCount % 6 == 0) {
                level.sendParticles(ParticleTypes.END_ROD,
                        this.getX(), this.getY() + 1.2 + Math.sin(this.tickCount * 0.1) * 0.25, this.getZ(),
                        1, 0.35, 0.2, 0.35, 0.01);
            }
            if (this.tickCount % 50 == 0) {
                WorldEventManager.TerminalDef def = WorldEventManager.findTerminal(this.terminalId);
                int accent = def != null ? def.accentArgb() : 0xFF42E8FF;
                com.example.doomsday.network.SpawnVfxS2C.broadcastPoint(level,
                        com.example.doomsday.network.VfxType.KINETIC_RING,
                        this.position().add(0, 0.2, 0), 2.8F, accent, 16, 0.0F);
            }
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player.level() instanceof ServerLevel && player instanceof ServerPlayer sp) {
            WorldEventManager.interactTerminal(sp, getTerminalId(), this.position());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }
}
