package com.example.doomsday.client.vfx;

import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import net.minecraft.world.phys.Vec3;

/**
 * Runtime state of one active procedural 3D visual effect instance on the client.
 */
final class VfxInstance {
    final VfxType type;
    final Vec3 p1;
    final Vec3 p2;
    final float radius;
    final int colorArgb;
    final int durationTicks;
    final int entityId;
    int ageTicks;
    long seed;

    VfxInstance(SpawnVfxS2C pkt, long seed) {
        this.type = pkt.vfxType();
        this.p1 = new Vec3(pkt.x1(), pkt.y1(), pkt.z1());
        this.p2 = new Vec3(pkt.x2(), pkt.y2(), pkt.z2());
        this.radius = pkt.radius();
        this.colorArgb = pkt.colorArgb();
        this.durationTicks = Math.max(1, pkt.durationTicks());
        this.entityId = pkt.entityId();
        this.ageTicks = 0;
        this.seed = seed;
    }

    boolean tick() {
        ageTicks++;
        // Re-seed jagged lightning bolts every 1–2 ticks for authentic crackling motion
        if ((type == VfxType.LIGHTNING_BOLT || type == VfxType.SEISMIC_CRACK_RING) && (ageTicks % 2 == 0)) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
        }
        return ageTicks >= durationTicks;
    }

    float progress(float partialTick) {
        return Math.min(1.0F, Math.max(0.0F, (ageTicks + partialTick) / (float) durationTicks));
    }
}
