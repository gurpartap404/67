package com.example.doomsday.client.vfx;

import com.example.doomsday.network.BeamStateS2C;
import com.example.doomsday.power.AbilitySlot;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Persistent frame-interpolated continuous beam renderer.
 * Tracks active beams per (entityId, slot) from BeamStateS2C and re-anchors
 * start/end points every single rendered frame using partialTick interpolation.
 *
 * Layered Fisk-style beam look:
 *   1. Thick outer colored glow halo
 *   2. Colored mid-sheath with slowly scrolling energy pulse bands
 *   3. Crisp solid white-hot inner core
 *   4. Hero-signature outer layer (double-helix for Doom, pulse rings for Iron Man,
 *      crackling jagged lightning arcs for Thor God-Blast)
 *   5. Constant glowing muzzle flare + pulsing impact flare at exact hit point
 */
public final class ContinuousBeamRenderer {
    private static final Map<BeamKey, ActiveBeam> ACTIVE = new HashMap<>();

    private ContinuousBeamRenderer() {}

    public static void handlePacket(BeamStateS2C pkt) {
        BeamKey key = new BeamKey(pkt.entityId(), pkt.slot());
        if (pkt.active()) {
            ACTIVE.put(key, new ActiveBeam(pkt.entityId(), pkt.slot(), pkt.colorHex(), pkt.range()));
        } else {
            ACTIVE.remove(key);
        }
    }

    public static boolean isLocalBeamActive(AbilitySlot slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        return ACTIVE.containsKey(new BeamKey(mc.player.getId(), slot));
    }

    public static boolean hasAnyActive() {
        return !ACTIVE.isEmpty();
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ACTIVE.clear();
            return;
        }
        Iterator<Map.Entry<BeamKey, ActiveBeam>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            ActiveBeam beam = it.next().getValue();
            Entity entity = mc.level.getEntity(beam.entityId);
            if (entity == null || !entity.isAlive()) {
                it.remove();
                continue;
            }
            beam.ageTicks++;
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }

    static void renderAll(VertexConsumer glowVc, Matrix4f mat, Vec3 camPos, float partialTick) {
        if (ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        for (ActiveBeam beam : ACTIVE.values()) {
            Entity owner = mc.level.getEntity(beam.entityId);
            if (owner == null || !owner.isAlive()) continue;

            float time = beam.ageTicks + partialTick;
            float fadeIn = Math.min(1.0F, time / 2.2F);
            Vec3 eye = owner.getEyePosition(partialTick);
            Vec3 look = owner.getViewVector(partialTick).normalize();
            Vec3 right = look.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() > 1.0E-4) right = right.normalize();
            else right = new Vec3(1, 0, 0);
            Vec3 up = right.cross(look).normalize();

            boolean isLocalFirstPerson = owner == mc.player && mc.options.getCameraType().isFirstPerson();
            boolean isChestUltimate = beam.slot == AbilitySlot.QUATERNARY;

            Vec3 start;
            if (isChestUltimate) {
                start = isLocalFirstPerson
                        ? eye.add(look.scale(0.85)).subtract(up.scale(0.24))
                        : owner.getPosition(partialTick).add(0, owner.getBbHeight() * 0.65, 0).add(look.scale(0.45));
            } else {
                start = isLocalFirstPerson
                        ? eye.add(look.scale(0.75)).add(right.scale(0.28)).subtract(up.scale(0.18))
                        : owner.getPosition(partialTick).add(0, owner.getBbHeight() * 0.72, 0)
                                .add(right.scale(0.38)).add(look.scale(0.42));
            }

            // Frame-smooth client raycast along interpolated view vector
            Vec3 maxEnd = eye.add(look.scale(beam.range));
            BlockHitResult blockHit = mc.level.clip(new ClipContext(
                    eye, maxEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, owner));
            Vec3 traceEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    owner, eye.add(look.scale(0.6)), traceEnd,
                    new AABB(eye, traceEnd).inflate(1.2),
                    e -> e != owner && e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    eye.distanceToSqr(traceEnd));
            Vec3 end = entityHit != null ? entityHit.getLocation() : traceEnd;
            if (end.distanceToSqr(start) < 0.25) {
                end = start.add(look.scale(2.0));
            }

            int cr = VfxGeometry.red(beam.colorHex);
            int cg = VfxGeometry.green(beam.colorHex);
            int cb = VfxGeometry.blue(beam.colorHex);

            float pulse = 0.90F + 0.14F * (float) Math.sin(time * 2.4F);
            float baseW = (isChestUltimate ? 0.34F : 0.15F) * fadeIn * pulse;
            boolean isGreenDoom = cg > cr + 60 && cg > cb + 40;
            boolean isCrimsonChaos = cr > cg + 80 && cr > cb + 40;
            boolean isLightningUlt = isChestUltimate && cb > cr + 40 && cg > cr + 30 && cr < 100 && beam.colorHex == 0xFF4CC4FF;

            // Layer 1: Wide outer colored glow halo
            VfxGeometry.drawCrossBeam(glowVc, mat, camPos, start, end, baseW * 2.25F,
                    cr, cg, cb, VfxGeometry.clampAlpha(0.36F * fadeIn), true);

            // Layer 2: Scrolling energy bands along beam length (muzzle -> impact)
            renderScrollingSheath(glowVc, mat, camPos, start, end, baseW * 1.15F, time, cr, cg, cb, fadeIn);

            // Layer 3: Solid crisp white-hot inner core
            VfxGeometry.drawCrossBeam(glowVc, mat, camPos, start, end, baseW * 0.50F,
                    250, 253, 255, VfxGeometry.clampAlpha(0.98F * fadeIn), true);

            // Layer 4: Hero-signature energy overlay
            if (isGreenDoom) {
                VfxGeometry.drawHelix(glowVc, mat, camPos, start, end,
                        baseW * 2.15F, baseW * 0.28F, 5.0F, time * 0.85F, 28,
                        cr, Math.min(255, cg + 35), cb, VfxGeometry.clampAlpha(0.88F * fadeIn));
                VfxGeometry.drawHelix(glowVc, mat, camPos, start, end,
                        baseW * 1.85F, baseW * 0.22F, 5.0F, -time * 1.05F + (float) Math.PI, 28,
                        195, 255, 205, VfxGeometry.clampAlpha(0.75F * fadeIn));
            } else if (isCrimsonChaos) {
                VfxGeometry.drawHelix(glowVc, mat, camPos, start, end,
                        baseW * 2.3F, baseW * 0.30F, 5.5F, time * 1.1F, 28,
                        255, 36, 78, VfxGeometry.clampAlpha(0.90F * fadeIn));
                VfxGeometry.drawHelix(glowVc, mat, camPos, start, end,
                        baseW * 1.9F, baseW * 0.22F, 5.5F, -time * 1.25F + (float) Math.PI, 28,
                        255, 190, 205, VfxGeometry.clampAlpha(0.78F * fadeIn));
            } else if (isLightningUlt) {
                renderWrappingArcs(glowVc, mat, camPos, start, end, baseW, time, cr, cg, cb, fadeIn);
            } else {
                renderSlidingPulseRings(glowVc, mat, camPos, start, end, baseW, time, cr, cg, cb, fadeIn);
            }

            // Layer 5: Constant glowing muzzle flare + pulsing impact flare
            float muzzleR = baseW * (3.2F + 0.55F * (float) Math.sin(time * 3.1F));
            VfxGeometry.drawFlareStar(glowVc, mat, camPos, start, muzzleR, 240, 252, 255, VfxGeometry.clampAlpha(0.92F * fadeIn));
            VfxGeometry.drawSphere(glowVc, mat, camPos, start, baseW * 1.15F, 4, 6,
                    cr, cg, cb, VfxGeometry.clampAlpha(0.68F * fadeIn), true);

            float impactR = baseW * (4.2F + 0.9F * (float) Math.sin(time * 3.6F));
            VfxGeometry.drawFlareStar(glowVc, mat, camPos, end, impactR, cr, cg, cb, VfxGeometry.clampAlpha(0.92F * fadeIn));
            VfxGeometry.drawSphere(glowVc, mat, camPos, end, baseW * 1.55F, 5, 8,
                    245, 252, 255, VfxGeometry.clampAlpha(0.72F * fadeIn), true);
            Vec3 hitDir = end.subtract(start).normalize();
            Vec3 ru = VfxGeometry.perpAny(hitDir);
            Vec3 rv = hitDir.cross(ru).normalize();
            float ringR = baseW * (2.6F + 1.4F * ((time * 0.25F) % 1.0F));
            VfxGeometry.drawRing(glowVc, mat, camPos, end.subtract(hitDir.scale(0.1)), ru, rv,
                    Math.max(0.04F, ringR - baseW * 0.35F), ringR + baseW * 0.35F, 18,
                    cr, cg, cb, VfxGeometry.clampAlpha(0.75F * fadeIn), true);
        }
    }

    private static void renderScrollingSheath(VertexConsumer vc, Matrix4f mat, Vec3 camPos,
                                              Vec3 start, Vec3 end, float width, float time,
                                              int cr, int cg, int cb, float fadeIn) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 0.2) return;
        int segs = Math.max(6, Math.min(22, (int) (len * 0.6)));
        for (int i = 0; i < segs; i++) {
            double t0 = (double) i / segs;
            double t1 = (double) (i + 1) / segs;
            float wave = 0.5F + 0.5F * (float) Math.sin((t0 * len * 0.55) - time * 1.35F);
            float w = width * (0.85F + 0.42F * wave);
            int a = VfxGeometry.clampAlpha((0.42F + 0.38F * wave) * fadeIn);
            VfxGeometry.drawCrossBeam(vc, mat, camPos,
                    start.add(diff.scale(t0)), start.add(diff.scale(t1)),
                    w, cr, cg, cb, a, true);
        }
    }

    private static void renderSlidingPulseRings(VertexConsumer vc, Matrix4f mat, Vec3 camPos,
                                                Vec3 start, Vec3 end, float baseW, float time,
                                                int cr, int cg, int cb, float fadeIn) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 1.0) return;
        Vec3 dir = diff.scale(1.0 / len);
        Vec3 u = VfxGeometry.perpAny(dir);
        Vec3 v = dir.cross(u).normalize();
        int count = Math.min(7, Math.max(2, (int) (len / 6.0)));
        for (int i = 0; i < count; i++) {
            float rt = ((float) i / count + (time * 0.14F)) % 1.0F;
            Vec3 rp = start.add(diff.scale(rt));
            float ringR = baseW * (1.85F + 1.55F * (float) Math.sin(rt * Math.PI));
            VfxGeometry.drawRing(vc, mat, camPos, rp, u, v,
                    Math.max(0.03F, ringR - baseW * 0.25F), ringR + baseW * 0.25F, 14,
                    220, 248, 255, VfxGeometry.clampAlpha(0.72F * fadeIn), true);
        }
    }

    private static void renderWrappingArcs(VertexConsumer vc, Matrix4f mat, Vec3 camPos,
                                           Vec3 start, Vec3 end, float baseW, float time,
                                           int cr, int cg, int cb, float fadeIn) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 1.0) return;
        Vec3 dir = diff.scale(1.0 / len);
        Vec3 u = VfxGeometry.perpAny(dir);
        Vec3 v = dir.cross(u).normalize();
        long seed = (long) (time * 0.75F) * 1315423911L;
        int segs = Math.max(8, Math.min(18, (int) (len * 0.45)));
        for (int arc = 0; arc < 2; arc++) {
            Vec3 prev = start;
            for (int i = 1; i <= segs; i++) {
                double t = (double) i / segs;
                double env = Math.sin(t * Math.PI);
                double ju = VfxGeometry.pseudoNoise(seed + arc * 977L + i * 73L) * baseW * 3.8 * env;
                double jv = VfxGeometry.pseudoNoise(seed + arc * 613L + i * 191L) * baseW * 3.8 * env;
                Vec3 next = start.add(diff.scale(t)).add(u.scale(ju)).add(v.scale(jv));
                VfxGeometry.drawCrossBeam(vc, mat, camPos, prev, next, baseW * 0.58F,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.78F * fadeIn), true);
                VfxGeometry.drawCrossBeam(vc, mat, camPos, prev, next, baseW * 0.22F,
                        250, 253, 255, VfxGeometry.clampAlpha(0.95F * fadeIn), true);
                prev = next;
            }
        }
    }

    private record BeamKey(int entityId, AbilitySlot slot) {}

    private static final class ActiveBeam {
        final int entityId;
        final AbilitySlot slot;
        final int colorHex;
        final float range;
        int ageTicks = 0;

        ActiveBeam(int entityId, AbilitySlot slot, int colorHex, float range) {
            this.entityId = entityId;
            this.slot = slot;
            this.colorHex = colorHex;
            this.range = range;
        }
    }
}
