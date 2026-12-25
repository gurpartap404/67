package com.example.doomsday.client.vfx;

import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Custom client-side procedural 3D VFX Engine rendering jagged animated lightning,
 * helical energy beams, hex domes, force bubbles, plasma rings, seismic cracks,
 * elastic tethers, and Vibranium Shield motion ribbons.
 */
public final class VfxManager {
    private static final int MAX_ACTIVE_EFFECTS = 260;
    private static final int MAX_SHIELD_TRAIL_POINTS = 18;

    private static final List<VfxInstance> ACTIVE = new ArrayList<>();
    private static final Map<Integer, ShieldTrail> SHIELD_TRAILS = new HashMap<>();
    private static long seedCounter = 0x9E3779B97F4A7C15L;

    private VfxManager() {}

    public static void spawn(SpawnVfxS2C pkt) {
        if (pkt.shakeIntensity() > 0.0F) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                double dist = Math.min(mc.player.position().distanceTo(new Vec3(pkt.x1(), pkt.y1(), pkt.z1())),
                        mc.player.position().distanceTo(new Vec3(pkt.x2(), pkt.y2(), pkt.z2())));
                float falloff = (float) Math.max(0.0, 1.0 - dist / 48.0);
                if (falloff > 0.01F) {
                    ScreenShakeState.addShake(pkt.shakeIntensity() * falloff);
                }
            }
        }
        if (pkt.vfxType() == VfxType.SCREEN_SHAKE) return;

        // Deduplicate tracking domes/bubbles on same entity so refreshing extends cleanly
        if (pkt.entityId() >= 0 && (pkt.vfxType() == VfxType.HEX_DOME || pkt.vfxType() == VfxType.FORCE_BUBBLE)) {
            ACTIVE.removeIf(v -> v.type == pkt.vfxType() && v.entityId == pkt.entityId());
        }

        if (ACTIVE.size() >= MAX_ACTIVE_EFFECTS) {
            ACTIVE.remove(0);
        }
        seedCounter = seedCounter * 6364136223846793005L + 1442695040888963407L;
        ACTIVE.add(new VfxInstance(pkt, seedCounter));
    }

    /** Records a live world position for a flying Vibranium Shield motion ribbon. */
    public static void recordShieldPos(int entityId, Vec3 pos) {
        ShieldTrail trail = SHIELD_TRAILS.computeIfAbsent(entityId, id -> new ShieldTrail());
        trail.ttlTicks = 8;
        Vec3 last = trail.points.peekLast();
        if (last == null || last.distanceToSqr(pos) > 0.015) {
            trail.points.addLast(pos);
            while (trail.points.size() > MAX_SHIELD_TRAIL_POINTS) {
                trail.points.removeFirst();
            }
        }
    }

    public static void tick() {
        ContinuousBeamRenderer.tick();
        Iterator<VfxInstance> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (it.next().tick()) it.remove();
        }
        Iterator<Map.Entry<Integer, ShieldTrail>> tit = SHIELD_TRAILS.entrySet().iterator();
        while (tit.hasNext()) {
            ShieldTrail trail = tit.next().getValue();
            trail.ttlTicks--;
            if (trail.ttlTicks <= 0) {
                tit.remove();
            } else if (trail.ttlTicks < 5 && !trail.points.isEmpty()) {
                trail.points.removeFirst();
            }
        }
    }

    public static void clear() {
        ACTIVE.clear();
        SHIELD_TRAILS.clear();
        ContinuousBeamRenderer.clear();
    }

    public static void render(PoseStack poseStack, Vec3 camPos, float partialTick,
                              MultiBufferSource.BufferSource bufferSource) {
        if (ACTIVE.isEmpty() && SHIELD_TRAILS.isEmpty() && !ContinuousBeamRenderer.hasAnyActive()) return;

        Minecraft mc = Minecraft.getInstance();
        Matrix4f mat = poseStack.last().pose();

        // Pass 1: Translucent non-additive shells (force bubbles, hex domes, elastic arm core)
        VertexConsumer quadVc = bufferSource.getBuffer(RenderTypes.debugQuads());
        boolean drewQuads = false;
        for (VfxInstance fx : ACTIVE) {
            float p = fx.progress(partialTick);
            switch (fx.type) {
                case HEX_DOME -> {
                    Vec3 center = resolveEntityCenter(mc, fx.entityId, fx.p1, partialTick);
                    float fade = edgeFade(p, 0.08F, 0.20F);
                    float r = fx.radius * (0.94F + 0.06F * (float) Math.sin((fx.ageTicks + partialTick) * 0.25F));
                    VfxGeometry.drawSphere(quadVc, mat, camPos, center, r, 6, 10,
                            VfxGeometry.red(fx.colorArgb), VfxGeometry.green(fx.colorArgb), VfxGeometry.blue(fx.colorArgb),
                            VfxGeometry.clampAlpha(0.14F * fade), true);
                    drewQuads = true;
                }
                case FORCE_BUBBLE -> {
                    Vec3 center = resolveEntityCenter(mc, fx.entityId, fx.p1, partialTick);
                    float fade = edgeFade(p, 0.08F, 0.20F);
                    float pulse = 1.0F + 0.035F * (float) Math.sin((fx.ageTicks + partialTick) * 0.35F);
                    VfxGeometry.drawSphere(quadVc, mat, camPos, center, fx.radius * pulse, 8, 12,
                            VfxGeometry.red(fx.colorArgb), VfxGeometry.green(fx.colorArgb), VfxGeometry.blue(fx.colorArgb),
                            VfxGeometry.clampAlpha(0.16F * fade), true);
                    drewQuads = true;
                }
                case ELASTIC_TETHER -> {
                    Vec3 start = resolveEntityCenter(mc, fx.entityId, fx.p1, partialTick);
                    float fade = 1.0F - p * p;
                    VfxGeometry.drawCrossBeam(quadVc, mat, camPos, start, fx.p2,
                            Math.max(0.08F, fx.radius * (1.0F - p * 0.35F)),
                            VfxGeometry.red(fx.colorArgb), VfxGeometry.green(fx.colorArgb), VfxGeometry.blue(fx.colorArgb),
                            VfxGeometry.clampAlpha(0.92F * fade), true);
                    drewQuads = true;
                }
                default -> {}
            }
        }
        if (drewQuads) {
            bufferSource.endBatch(RenderTypes.debugQuads());
        }

        // Pass 2: Fullbright additive glowing VFX (persistent beams, lightning, rings, fire, ribbons)
        VertexConsumer glowVc = bufferSource.getBuffer(RenderTypes.lightning());
        ContinuousBeamRenderer.renderAll(glowVc, mat, camPos, partialTick);
        for (VfxInstance fx : ACTIVE) {
            renderGlowEffect(mc, glowVc, mat, camPos, fx, partialTick);
        }
        // Cap's Vibranium Shield glowing blue/white motion ribbons
        for (ShieldTrail trail : SHIELD_TRAILS.values()) {
            renderShieldRibbon(glowVc, mat, camPos, trail);
        }
        bufferSource.endBatch(RenderTypes.lightning());
    }

    private static void renderGlowEffect(Minecraft mc, VertexConsumer vc, Matrix4f mat,
                                         Vec3 camPos, VfxInstance fx, float partialTick) {
        float p = fx.progress(partialTick);
        int cr = VfxGeometry.red(fx.colorArgb);
        int cg = VfxGeometry.green(fx.colorArgb);
        int cb = VfxGeometry.blue(fx.colorArgb);
        float time = fx.ageTicks + partialTick;

        switch (fx.type) {
            case LIGHTNING_BOLT -> {
                float fade = (1.0F - p);
                float alpha = fade * (0.85F + 0.15F * (float) Math.sin(time * 2.5F));
                renderJaggedBolt(vc, mat, camPos, fx.p1, fx.p2, fx.radius, fx.seed, cr, cg, cb, alpha);
                // Expanding ground electric ring at impact point p2
                float ringR = 0.5F + p * Math.max(2.6F, fx.radius * 5.0F);
                VfxGeometry.drawFlatAndVerticalRing(vc, mat, camPos, fx.p2.add(0, 0.08, 0),
                        ringR, 0.14F, 0.55F * fade, 20,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.65F * fade * fade));
            }
            case LIGHTNING_RING -> {
                float fade = 1.0F - p;
                float ringR = fx.radius * (0.18F + 0.85F * easeOut(p));
                VfxGeometry.drawJaggedRing(vc, mat, camPos, fx.p1.add(0, 0.12, 0),
                        ringR, 0.09F, 0.32F, 24, fx.seed + fx.ageTicks * 31L,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.9F * fade));
                VfxGeometry.drawFlatAndVerticalRing(vc, mat, camPos, fx.p1.add(0, 0.08, 0),
                        ringR * 0.92F, 0.16F, 0.65F * fade, 24,
                        230, 245, 255, VfxGeometry.clampAlpha(0.55F * fade * fade));
            }
            case GREEN_LASER_BEAM -> {
                float fade = 1.0F - p * p;
                float beamW = Math.max(0.08F, fx.radius);
                // Outer emerald halo
                VfxGeometry.drawCrossBeam(vc, mat, camPos, fx.p1, fx.p2, beamW * 1.65F,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.55F * fade), true);
                // Bright yellow-green inner laser core
                VfxGeometry.drawCrossBeam(vc, mat, camPos, fx.p1, fx.p2, beamW * 0.58F,
                        220, 255, 225, VfxGeometry.clampAlpha(0.95F * fade), true);
                // Spinning double-helix outer eldritch strands
                VfxGeometry.drawHelix(vc, mat, camPos, fx.p1, fx.p2,
                        beamW * 2.5F, beamW * 0.32F, 4.5F, time * 1.15F, 26,
                        cr, Math.min(255, cg + 35), cb, VfxGeometry.clampAlpha(0.85F * fade));
                VfxGeometry.drawHelix(vc, mat, camPos, fx.p1, fx.p2,
                        beamW * 2.1F, beamW * 0.24F, 4.5F, -time * 1.35F + (float) Math.PI, 26,
                        180, 255, 195, VfxGeometry.clampAlpha(0.75F * fade));
                // Glowing muzzle & impact flares
                VfxGeometry.drawFlareStar(vc, mat, camPos, fx.p1, beamW * 3.4F, 210, 255, 215, VfxGeometry.clampAlpha(0.9F * fade));
                VfxGeometry.drawFlareStar(vc, mat, camPos, fx.p2, beamW * 4.8F, cr, cg, cb, VfxGeometry.clampAlpha(0.92F * fade));
            }
            case HEX_DOME -> {
                Vec3 center = resolveEntityCenter(mc, fx.entityId, fx.p1, partialTick);
                float fade = edgeFade(p, 0.08F, 0.20F);
                float r = fx.radius * (0.94F + 0.06F * (float) Math.sin(time * 0.25F));
                VfxGeometry.drawDomeWireframe(vc, mat, camPos, center, r, time * 0.06F, 0.045F, 8,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.82F * fade));
            }
            case GREEN_SHOCKWAVE -> {
                float fade = 1.0F - p;
                float ringR = fx.radius * (0.14F + 0.90F * easeOut(p));
                VfxGeometry.drawFlatAndVerticalRing(vc, mat, camPos, fx.p1.add(0, 0.14, 0),
                        ringR, 0.24F + 0.12F * (1.0F - p), 1.35F * fade, 28,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.82F * fade));
                VfxGeometry.drawRing(vc, mat, camPos, fx.p1.add(0, 0.28, 0),
                        new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                        Math.max(0.08F, ringR * 0.62F), ringR * 0.72F, 24,
                        210, 255, 215, VfxGeometry.clampAlpha(0.65F * fade * fade), true);
            }
            case PLASMA_BEAM -> {
                float fade = 1.0F - p * p;
                float w = Math.max(0.07F, fx.radius);
                // Cyan outer halo
                VfxGeometry.drawCrossBeam(vc, mat, camPos, fx.p1, fx.p2, w * 1.55F,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.58F * fade), true);
                // Crisp white plasma core
                VfxGeometry.drawCrossBeam(vc, mat, camPos, fx.p1, fx.p2, w * 0.56F,
                        240, 252, 255, VfxGeometry.clampAlpha(0.98F * fade), true);
                // Expanding concentric pulse rings sliding down the beam path
                Vec3 diff = fx.p2.subtract(fx.p1);
                double len = diff.length();
                if (len > 0.5) {
                    Vec3 dir = diff.scale(1.0 / len);
                    Vec3 u = VfxGeometry.perpAny(dir);
                    Vec3 v = dir.cross(u).normalize();
                    int ringCount = Math.min(8, Math.max(2, (int) (len / 5.5)));
                    for (int i = 0; i < ringCount; i++) {
                        float rt = ((float) i / ringCount + p * 0.75F) % 1.0F;
                        Vec3 rp = fx.p1.add(diff.scale(rt));
                        float pulseR = w * (2.2F + 2.6F * rt);
                        VfxGeometry.drawRing(vc, mat, camPos, rp, u, v,
                                Math.max(0.05F, pulseR - w * 0.35F), pulseR + w * 0.35F, 16,
                                215, 248, 255, VfxGeometry.clampAlpha(0.75F * fade * (1.0F - rt * 0.4F)), true);
                    }
                }
                VfxGeometry.drawFlareStar(vc, mat, camPos, fx.p1, w * 3.0F, 235, 252, 255, VfxGeometry.clampAlpha(0.92F * fade));
                VfxGeometry.drawFlareStar(vc, mat, camPos, fx.p2, w * 4.5F, cr, cg, cb, VfxGeometry.clampAlpha(0.92F * fade));
            }
            case THRUSTER_FLARE -> {
                float fade = 1.0F - p;
                Vec3 dir = fx.p2.subtract(fx.p1);
                if (dir.lengthSqr() < 1.0E-4) dir = new Vec3(0, -1, 0);
                dir = dir.normalize();
                Vec3 tip = fx.p1.add(dir.scale(fx.radius * (1.35F + 0.35F * (1.0F - p))));
                // Outer glowing orange/amber cone
                VfxGeometry.drawTaperedCrossBeam(vc, mat, camPos, fx.p1, tip,
                        fx.radius * 0.24F, 0.03F,
                        255, 250, 220, VfxGeometry.clampAlpha(0.95F * fade),
                        cr, cg, cb, VfxGeometry.clampAlpha(0.15F * fade), true);
                // Hot blue/white inner core
                Vec3 coreTip = fx.p1.add(dir.scale(fx.radius * 0.72F));
                VfxGeometry.drawTaperedCrossBeam(vc, mat, camPos, fx.p1, coreTip,
                        fx.radius * 0.14F, 0.02F,
                        215, 245, 255, VfxGeometry.clampAlpha(0.98F * fade),
                        90, 210, 255, VfxGeometry.clampAlpha(0.35F * fade), true);
            }
            case MISSILE_RIBBON -> {
                float fade = 1.0F - p;
                Vec3 diff = fx.p2.subtract(fx.p1);
                Vec3 mid = fx.p1.add(diff.scale(0.5)).add(
                        VfxGeometry.pseudoNoise(fx.seed) * 1.4,
                        0.7 + Math.abs(VfxGeometry.pseudoNoise(fx.seed + 17)) * 1.2,
                        VfxGeometry.pseudoNoise(fx.seed + 31) * 1.4);
                Vec3 prev = fx.p1;
                int segs = 10;
                for (int i = 1; i <= segs; i++) {
                    double t = (double) i / segs;
                    double omt = 1.0 - t;
                    Vec3 pt = fx.p1.scale(omt * omt).add(mid.scale(2 * omt * t)).add(fx.p2.scale(t * t));
                    float w = fx.radius * (0.55F + 0.5F * (float) t);
                    VfxGeometry.drawCrossBeam(vc, mat, camPos, prev, pt, w,
                            cr, cg, cb, VfxGeometry.clampAlpha(0.80F * fade), true);
                    VfxGeometry.drawCrossBeam(vc, mat, camPos, prev, pt, w * 0.42F,
                            255, 245, 210, VfxGeometry.clampAlpha(0.95F * fade), true);
                    prev = pt;
                }
            }
            case SOLAR_BLAST -> {
                float fade = 1.0F - p;
                float rOuter = fx.radius * (0.20F + 0.85F * easeOut(p));
                // Outer fiery orange sphere
                VfxGeometry.drawSphere(vc, mat, camPos, fx.p1, rOuter, 6, 10,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.45F * fade), true);
                // Middle gold sphere
                VfxGeometry.drawSphere(vc, mat, camPos, fx.p1, rOuter * 0.68F, 6, 8,
                        255, 200, 60, VfxGeometry.clampAlpha(0.65F * fade), true);
                // Inner white-hot solar core
                VfxGeometry.drawSphere(vc, mat, camPos, fx.p1, rOuter * 0.38F, 5, 8,
                        255, 250, 220, VfxGeometry.clampAlpha(0.88F * fade * fade), true);
                // Equatorial fire ring + ember ribbons
                VfxGeometry.drawFlatAndVerticalRing(vc, mat, camPos, fx.p1.add(0, 0.2, 0),
                        rOuter * 1.15F, 0.22F, 0.9F * fade, 24,
                        255, 140, 30, VfxGeometry.clampAlpha(0.75F * fade));
            }
            case SOLAR_RING -> {
                float fade = 1.0F - p;
                float ringR = fx.radius * (0.16F + 0.88F * easeOut(p));
                VfxGeometry.drawFlatAndVerticalRing(vc, mat, camPos, fx.p1.add(0, 0.14, 0),
                        ringR, 0.26F, 1.05F * fade, 24,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.85F * fade));
                VfxGeometry.drawRing(vc, mat, camPos, fx.p1.add(0, 0.22, 0),
                        new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                        Math.max(0.05F, ringR * 0.72F), ringR * 0.82F, 24,
                        255, 238, 170, VfxGeometry.clampAlpha(0.65F * fade * fade), true);
            }
            case KINETIC_RING -> {
                float fade = 1.0F - p;
                float ringR = fx.radius * (0.20F + 0.85F * easeOut(p));
                Vec3 diff = fx.p2.subtract(fx.p1);
                if (diff.lengthSqr() > 0.04) {
                    // Directional air-burst ring facing along motion
                    Vec3 dir = diff.normalize();
                    Vec3 u = VfxGeometry.perpAny(dir);
                    Vec3 v = dir.cross(u).normalize();
                    VfxGeometry.drawRing(vc, mat, camPos, fx.p1, u, v,
                            Math.max(0.05F, ringR - 0.18F), ringR + 0.18F, 24,
                            cr, cg, cb, VfxGeometry.clampAlpha(0.88F * fade), true);
                    VfxGeometry.drawRing(vc, mat, camPos, fx.p1.add(dir.scale(0.55)), u, v,
                            Math.max(0.05F, ringR * 0.72F - 0.10F), ringR * 0.72F + 0.10F, 20,
                            245, 252, 255, VfxGeometry.clampAlpha(0.70F * fade * fade), true);
                } else {
                    // Horizontal ground impact air-ring
                    VfxGeometry.drawFlatAndVerticalRing(vc, mat, camPos, fx.p1.add(0, 0.14, 0),
                            ringR, 0.22F, 0.85F * fade, 24,
                            cr, cg, cb, VfxGeometry.clampAlpha(0.85F * fade));
                    VfxGeometry.drawRing(vc, mat, camPos, fx.p1.add(0, 0.22, 0),
                            new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                            Math.max(0.05F, ringR * 0.70F), ringR * 0.78F, 24,
                            245, 252, 255, VfxGeometry.clampAlpha(0.65F * fade * fade), true);
                }
            }
            case FORCE_BUBBLE -> {
                Vec3 center = resolveEntityCenter(mc, fx.entityId, fx.p1, partialTick);
                float fade = edgeFade(p, 0.08F, 0.20F);
                float pulse = 1.0F + 0.035F * (float) Math.sin(time * 0.35F);
                VfxGeometry.drawDomeWireframe(vc, mat, camPos, center, fx.radius * pulse, -time * 0.045F, 0.032F, 6,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.62F * fade));
            }
            case SONIC_WAVE -> {
                float fade = 1.0F - p;
                Vec3 diff = fx.p2.subtract(fx.p1);
                Vec3 dir = diff.lengthSqr() > 0.01 ? diff.normalize() : new Vec3(0, 0, 1);
                Vec3 right = dir.cross(new Vec3(0, 1, 0));
                right = right.lengthSqr() > 1.0E-4 ? right.normalize() : new Vec3(1, 0, 0);
                // 3 expanding curved sonic wavefronts rushing forward
                for (int w = 0; w < 3; w++) {
                    float wt = Math.max(0.0F, Math.min(1.0F, p * 1.15F - w * 0.14F));
                    Vec3 c = fx.p1.add(dir.scale(0.8 + wt * fx.radius * 1.55F));
                    float rad = 0.85F + wt * fx.radius * 0.65F;
                    float wa = fade * (1.0F - w * 0.22F);
                    VfxGeometry.drawSweepArc(vc, mat, camPos, c, dir, right, rad, 0.22F,
                            (float) (Math.PI * 0.72), 0.0F, 18,
                            cr, cg, cb, VfxGeometry.clampAlpha(0.88F * wa));
                }
            }
            case GRAVITY_IMPLOSION -> {
                if (p < 0.55F) {
                    // Phase 1: imploding violet-cyan rings pulling sharply inward
                    float it = p / 0.55F;
                    float rad = fx.radius * (1.0F - it * 0.82F);
                    VfxGeometry.drawRing(vc, mat, camPos, fx.p1, new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                            Math.max(0.05F, rad - 0.22F), rad + 0.22F, 28,
                            180, 95, 255, VfxGeometry.clampAlpha(0.85F * (0.4F + 0.6F * it)), true);
                    VfxGeometry.drawRing(vc, mat, camPos, fx.p1, new Vec3(1, 0, 0), new Vec3(0, 1, 0),
                            Math.max(0.05F, rad * 0.85F - 0.16F), rad * 0.85F + 0.16F, 24,
                            95, 235, 255, VfxGeometry.clampAlpha(0.75F * (0.4F + 0.6F * it)), true);
                    VfxGeometry.drawSphere(vc, mat, camPos, fx.p1, 0.45F + it * 1.1F, 5, 8,
                            140, 80, 255, VfxGeometry.clampAlpha(0.45F + 0.35F * it), true);
                } else {
                    // Phase 2: snapping outward in a bright violet-cyan detonation
                    float et = (p - 0.55F) / 0.45F;
                    float fade = 1.0F - et;
                    float rad = fx.radius * (0.18F + 1.12F * easeOut(et));
                    VfxGeometry.drawSphere(vc, mat, camPos, fx.p1, rad * 0.58F, 6, 10,
                            210, 240, 255, VfxGeometry.clampAlpha(0.65F * fade), true);
                    VfxGeometry.drawFlatAndVerticalRing(vc, mat, camPos, fx.p1.add(0, 0.12, 0),
                            rad, 0.30F, 1.55F * fade, 28,
                            180, 110, 255, VfxGeometry.clampAlpha(0.90F * fade));
                    VfxGeometry.drawRing(vc, mat, camPos, fx.p1.add(0, 0.35, 0),
                            new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                            Math.max(0.05F, rad * 0.76F), rad * 0.86F, 24,
                            110, 240, 255, VfxGeometry.clampAlpha(0.80F * fade), true);
                }
            }
            case ELASTIC_TETHER -> {
                Vec3 start = resolveEntityCenter(mc, fx.entityId, fx.p1, partialTick);
                float fade = 1.0F - p;
                VfxGeometry.drawCrossBeam(vc, mat, camPos, start, fx.p2,
                        Math.max(0.04F, fx.radius * 0.55F),
                        220, 245, 255, VfxGeometry.clampAlpha(0.55F * fade), true);
                VfxGeometry.drawFlareStar(vc, mat, camPos, fx.p2, 0.55F, cr, cg, cb, VfxGeometry.clampAlpha(0.85F * fade));
            }
            case SWEEP_ARC -> {
                float fade = 1.0F - p;
                Vec3 diff = fx.p2.subtract(fx.p1);
                Vec3 flat = new Vec3(diff.x, 0, diff.z);
                Vec3 fwd = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(0, 0, 1);
                Vec3 right = fwd.cross(new Vec3(0, 1, 0)).normalize();
                float sweepAngle = (p - 0.5F) * 1.15F;
                float r = fx.radius * (0.72F + 0.32F * easeOut(p));
                VfxGeometry.drawSweepArc(vc, mat, camPos, fx.p1.add(0, 0.2, 0), fwd, right,
                        r, 0.48F * (0.5F + 0.5F * fade), (float) (Math.PI * 0.92), sweepAngle, 24,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.88F * fade));
                VfxGeometry.drawSweepArc(vc, mat, camPos, fx.p1.add(0, 0.28, 0), fwd, right,
                        r * 0.96F, 0.18F, (float) (Math.PI * 0.85), sweepAngle, 24,
                        245, 252, 255, VfxGeometry.clampAlpha(0.95F * fade * fade));
            }
            case SEISMIC_CRACK_RING -> {
                float fade = 1.0F - p;
                float rOuter = fx.radius * (0.20F + 0.85F * easeOut(p));
                VfxGeometry.drawJaggedRing(vc, mat, camPos, fx.p1.add(0, 0.08, 0),
                        rOuter, 0.16F, 0.48F, 26, fx.seed,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.92F * fade));
                VfxGeometry.drawJaggedRing(vc, mat, camPos, fx.p1.add(0, 0.06, 0),
                        rOuter * 0.62F, 0.11F, 0.34F, 18, fx.seed + 997L,
                        255, 200, 90, VfxGeometry.clampAlpha(0.75F * fade * fade));
                // Radiating fissure crack lines outward from epicenter
                int cracks = 7;
                for (int i = 0; i < cracks; i++) {
                    double ang = (Math.PI * 2.0 * i) / cracks + VfxGeometry.pseudoNoise(fx.seed + i * 53L) * 0.28;
                    Vec3 prev = fx.p1.add(0, 0.1, 0);
                    for (int s = 1; s <= 4; s++) {
                        float t = s / 4.0F;
                        double jag = VfxGeometry.pseudoNoise(fx.seed + i * 197L + s * 31L) * 0.45;
                        Vec3 next = fx.p1.add(
                                Math.cos(ang) * rOuter * t - Math.sin(ang) * jag,
                                0.08 + (1.0 - t) * 0.08,
                                Math.sin(ang) * rOuter * t + Math.cos(ang) * jag);
                        VfxGeometry.drawCrossBeam(vc, mat, camPos, prev, next, 0.10F * (1.0F - t * 0.4F),
                                cr, cg, cb, VfxGeometry.clampAlpha(0.88F * fade), true);
                        prev = next;
                    }
                }
            }
            case IMPACT_SPARK_BURST -> {
                float fade = 1.0F - p;
                int sparks = 10;
                for (int i = 0; i < sparks; i++) {
                    double dx = VfxGeometry.pseudoNoise(fx.seed + i * 101L);
                    double dy = Math.abs(VfxGeometry.pseudoNoise(fx.seed + i * 211L)) * 0.9 - 0.15;
                    double dz = VfxGeometry.pseudoNoise(fx.seed + i * 307L);
                    Vec3 d = new Vec3(dx, dy, dz);
                    if (d.lengthSqr() < 1.0E-4) d = new Vec3(1, 0.3, 0);
                    d = d.normalize();
                    Vec3 a = fx.p1.add(d.scale(p * fx.radius * 0.45));
                    Vec3 b = fx.p1.add(d.scale((0.25 + p * 0.85) * fx.radius));
                    VfxGeometry.drawTaperedCrossBeam(vc, mat, camPos, a, b, 0.06F, 0.015F,
                            255, 255, 255, VfxGeometry.clampAlpha(0.95F * fade),
                            cr, cg, cb, VfxGeometry.clampAlpha(0.25F * fade), true);
                }
                VfxGeometry.drawFlareStar(vc, mat, camPos, fx.p1, fx.radius * 0.65F * fade, 255, 255, 255,
                        VfxGeometry.clampAlpha(0.9F * fade));
            }
            case BEACON_PING -> {
                float fade = edgeFade(p, 0.08F, 0.25F);
                float pulse = 0.72F + 0.28F * (float) Math.sin(time * 0.45F);
                Vec3 top = fx.p1.add(0, Math.max(28.0, fx.p2.y - fx.p1.y), 0);
                float w = Math.max(0.22F, fx.radius);
                VfxGeometry.drawCrossBeam(vc, mat, camPos, fx.p1, top, w * 1.4F,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.32F * fade * pulse), true);
                VfxGeometry.drawCrossBeam(vc, mat, camPos, fx.p1, top, w * 0.42F,
                        255, 255, 255, VfxGeometry.clampAlpha(0.62F * fade * pulse), true);
                float ringR = 1.6F + 2.8F * easeOut((time * 0.08F) % 1.0F);
                VfxGeometry.drawFlatAndVerticalRing(vc, mat, camPos, fx.p1.add(0, 0.16, 0),
                        ringR, 0.18F, 0.75F * fade, 22,
                        cr, cg, cb, VfxGeometry.clampAlpha(0.82F * fade));
            }
            case SKY_TRAFFIC_STREAK -> {
                float fade = edgeFade(p, 0.12F, 0.18F);
                Vec3 diff = fx.p2.subtract(fx.p1);
                Vec3 head = fx.p1.add(diff.scale(p));
                double tailT = Math.max(0.0, p - 0.18);
                Vec3 tail = fx.p1.add(diff.scale(tailT));
                float w = Math.max(0.16F, fx.radius);
                VfxGeometry.drawTaperedCrossBeam(vc, mat, camPos, head, tail,
                        w, 0.02F,
                        255, 255, 255, VfxGeometry.clampAlpha(0.92F * fade),
                        cr, cg, cb, VfxGeometry.clampAlpha(0.05F * fade), true);
                VfxGeometry.drawFlareStar(vc, mat, camPos, head, w * 2.4F, 240, 252, 255,
                        VfxGeometry.clampAlpha(0.85F * fade));
            }
            case SCREEN_SHAKE -> {}
        }
    }

    private static void renderJaggedBolt(VertexConsumer vc, Matrix4f mat, Vec3 camPos,
                                         Vec3 start, Vec3 end, float width, long seed,
                                         int haloR, int haloG, int haloB, float alpha) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 0.2) return;
        Vec3 dir = diff.scale(1.0 / len);
        Vec3 u = VfxGeometry.perpAny(dir);
        Vec3 v = dir.cross(u).normalize();

        int segs = Math.max(8, Math.min(20, (int) (len * 0.55)));
        Vec3[] pts = new Vec3[segs + 1];
        pts[0] = start;
        pts[segs] = end;
        double jitterAmp = Math.min(2.6, Math.max(0.45, len * 0.075));
        for (int i = 1; i < segs; i++) {
            double t = (double) i / segs;
            double envelope = Math.sin(t * Math.PI);
            double ju = VfxGeometry.pseudoNoise(seed + i * 7919L) * jitterAmp * envelope;
            double jv = VfxGeometry.pseudoNoise(seed + i * 104729L) * jitterAmp * envelope;
            pts[i] = start.add(diff.scale(t)).add(u.scale(ju)).add(v.scale(jv));
        }

        float haloW = Math.max(0.14F, width);
        float coreW = haloW * 0.34F;
        int ha = VfxGeometry.clampAlpha(0.55F * alpha);
        int ca = VfxGeometry.clampAlpha(0.98F * alpha);

        for (int i = 0; i < segs; i++) {
            VfxGeometry.drawCrossBeam(vc, mat, camPos, pts[i], pts[i + 1], haloW, haloR, haloG, haloB, ha, true);
            VfxGeometry.drawCrossBeam(vc, mat, camPos, pts[i], pts[i + 1], coreW, 255, 255, 255, ca, true);
        }

        // 2–3 branching sub-bolts flickering outward off the main trunk
        int branches = 2 + ((seed & 1L) != 0 ? 1 : 0);
        for (int b = 0; b < branches; b++) {
            int forkIdx = Math.max(1, Math.min(segs - 2, (int) (segs * (0.22 + b * 0.27))));
            Vec3 bStart = pts[forkIdx];
            double angle = VfxGeometry.pseudoNoise(seed + b * 4001L) * Math.PI;
            Vec3 bDir = dir.scale(0.62)
                    .add(u.scale(Math.cos(angle) * 0.72))
                    .add(v.scale(Math.sin(angle) * 0.72)).normalize();
            double bLen = Math.min(9.5, len * (0.22 + 0.12 * Math.abs(VfxGeometry.pseudoNoise(seed + b * 919L))));
            Vec3 prev = bStart;
            int bSegs = 4;
            for (int s = 1; s <= bSegs; s++) {
                double t = (double) s / bSegs;
                double ju = VfxGeometry.pseudoNoise(seed + b * 777L + s * 131L) * 0.65;
                double jv = VfxGeometry.pseudoNoise(seed + b * 555L + s * 263L) * 0.65;
                Vec3 next = bStart.add(bDir.scale(bLen * t)).add(u.scale(ju)).add(v.scale(jv));
                float bw = haloW * (0.55F - 0.30F * (float) t);
                VfxGeometry.drawCrossBeam(vc, mat, camPos, prev, next, bw,
                        haloR, haloG, haloB, VfxGeometry.clampAlpha(0.45F * alpha), true);
                VfxGeometry.drawCrossBeam(vc, mat, camPos, prev, next, bw * 0.36F,
                        245, 252, 255, VfxGeometry.clampAlpha(0.85F * alpha), true);
                prev = next;
            }
        }
    }

    private static void renderShieldRibbon(VertexConsumer vc, Matrix4f mat, Vec3 camPos, ShieldTrail trail) {
        int n = trail.points.size();
        if (n < 2) return;
        Vec3 prev = null;
        int idx = 0;
        for (Vec3 pt : trail.points) {
            if (prev != null) {
                float t = (float) idx / (n - 1);
                float width = 0.05F + 0.16F * t;
                // Blue outer motion ribbon + white inner streak
                VfxGeometry.drawCrossBeam(vc, mat, camPos, prev, pt, width,
                        55, 165, 255, VfxGeometry.clampAlpha(0.68F * t), true);
                VfxGeometry.drawCrossBeam(vc, mat, camPos, prev, pt, width * 0.42F,
                        235, 248, 255, VfxGeometry.clampAlpha(0.90F * t), true);
            }
            prev = pt;
            idx++;
        }
    }

    private static Vec3 resolveEntityCenter(Minecraft mc, int entityId, Vec3 fallback, float partialTick) {
        if (entityId >= 0 && mc.level != null) {
            Entity e = mc.level.getEntity(entityId);
            if (e != null) {
                return e.getPosition(partialTick).add(0, e.getBbHeight() * 0.52, 0);
            }
        }
        return fallback;
    }

    private static float easeOut(float t) {
        float inv = 1.0F - t;
        return 1.0F - inv * inv * inv;
    }

    private static float edgeFade(float p, float fadeIn, float fadeOut) {
        if (p < fadeIn) return p / Math.max(0.001F, fadeIn);
        if (p > 1.0F - fadeOut) return Math.max(0.0F, (1.0F - p) / Math.max(0.001F, fadeOut));
        return 1.0F;
    }

    private static final class ShieldTrail {
        final Deque<Vec3> points = new ArrayDeque<>();
        int ttlTicks = 8;
    }
}
