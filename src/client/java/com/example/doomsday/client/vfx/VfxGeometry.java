package com.example.doomsday.client.vfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Low-level fullbright POSITION_COLOR quad emitters compatible with
 * MC 1.21.11 RenderTypes.lightning() (additive) and RenderTypes.debugQuads() (translucent).
 * Uses crossed ribbon quads instead of GL lines so widths remain consistent under Sodium.
 */
final class VfxGeometry {
    private VfxGeometry() {}

    static int red(int argb) { return (argb >> 16) & 0xFF; }
    static int green(int argb) { return (argb >> 8) & 0xFF; }
    static int blue(int argb) { return argb & 0xFF; }

    static int clampAlpha(float alpha) {
        return Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
    }

    static Vec3 perpAny(Vec3 dir) {
        Vec3 ref = Math.abs(dir.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 p = dir.cross(ref);
        return p.lengthSqr() > 1.0E-6 ? p.normalize() : new Vec3(1, 0, 0);
    }

    static void quad(VertexConsumer vc, Matrix4f mat,
                     float x0, float y0, float z0,
                     float x1, float y1, float z1,
                     float x2, float y2, float z2,
                     float x3, float y3, float z3,
                     int r, int g, int b, int a, boolean doubleSided) {
        if (a <= 1) return;
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);
        if (doubleSided) {
            vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);
            vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
            vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
            vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
        }
    }

    static void quadGrad(VertexConsumer vc, Matrix4f mat,
                         float x0, float y0, float z0, int r0, int g0, int b0, int a0,
                         float x1, float y1, float z1, int r1, int g1, int b1, int a1,
                         float x2, float y2, float z2, int r2, int g2, int b2, int a2,
                         float x3, float y3, float z3, int r3, int g3, int b3, int a3,
                         boolean doubleSided) {
        if (a0 <= 1 && a1 <= 1 && a2 <= 1 && a3 <= 1) return;
        vc.addVertex(mat, x0, y0, z0).setColor(r0, g0, b0, a0);
        vc.addVertex(mat, x1, y1, z1).setColor(r1, g1, b1, a1);
        vc.addVertex(mat, x2, y2, z2).setColor(r2, g2, b2, a2);
        vc.addVertex(mat, x3, y3, z3).setColor(r3, g3, b3, a3);
        if (doubleSided) {
            vc.addVertex(mat, x3, y3, z3).setColor(r3, g3, b3, a3);
            vc.addVertex(mat, x2, y2, z2).setColor(r2, g2, b2, a2);
            vc.addVertex(mat, x1, y1, z1).setColor(r1, g1, b1, a1);
            vc.addVertex(mat, x0, y0, z0).setColor(r0, g0, b0, a0);
        }
    }

    /**
     * Draws a thick 3D beam segment using two perpendicular crossed quads (camera-independent volume).
     */
    static void drawCrossBeam(VertexConsumer vc, Matrix4f mat, Vec3 camPos,
                              Vec3 a, Vec3 b, float halfWidth,
                              int r, int g, int bCol, int alpha, boolean doubleSided) {
        Vec3 diff = b.subtract(a);
        double lenSq = diff.lengthSqr();
        if (lenSq < 1.0E-6) return;
        Vec3 dir = diff.scale(1.0 / Math.sqrt(lenSq));
        Vec3 u = perpAny(dir).scale(halfWidth);
        Vec3 v = dir.cross(u).normalize().scale(halfWidth);

        float ax = (float) (a.x - camPos.x), ay = (float) (a.y - camPos.y), az = (float) (a.z - camPos.z);
        float bx = (float) (b.x - camPos.x), by = (float) (b.y - camPos.y), bz = (float) (b.z - camPos.z);

        float ux = (float) u.x, uy = (float) u.y, uz = (float) u.z;
        float vx = (float) v.x, vy = (float) v.y, vz = (float) v.z;

        quad(vc, mat,
                ax - ux, ay - uy, az - uz,
                ax + ux, ay + uy, az + uz,
                bx + ux, by + uy, bz + uz,
                bx - ux, by - uy, bz - uz,
                r, g, bCol, alpha, doubleSided);

        quad(vc, mat,
                ax - vx, ay - vy, az - vz,
                ax + vx, ay + vy, az + vz,
                bx + vx, by + vy, bz + vz,
                bx - vx, by - vy, bz - vz,
                r, g, bCol, alpha, doubleSided);
    }

    /**
     * Draws a tapered ribbon segment from widthA to widthB (for flames, thrusters, trails).
     */
    static void drawTaperedCrossBeam(VertexConsumer vc, Matrix4f mat, Vec3 camPos,
                                     Vec3 a, Vec3 b, float widthA, float widthB,
                                     int rA, int gA, int bA, int alphaA,
                                     int rB, int gB, int bB, int alphaB,
                                     boolean doubleSided) {
        Vec3 diff = b.subtract(a);
        double lenSq = diff.lengthSqr();
        if (lenSq < 1.0E-6) return;
        Vec3 dir = diff.scale(1.0 / Math.sqrt(lenSq));
        Vec3 uDir = perpAny(dir);
        Vec3 vDir = dir.cross(uDir).normalize();

        float ax = (float) (a.x - camPos.x), ay = (float) (a.y - camPos.y), az = (float) (a.z - camPos.z);
        float bx = (float) (b.x - camPos.x), by = (float) (b.y - camPos.y), bz = (float) (b.z - camPos.z);

        float uxA = (float) (uDir.x * widthA), uyA = (float) (uDir.y * widthA), uzA = (float) (uDir.z * widthA);
        float uxB = (float) (uDir.x * widthB), uyB = (float) (uDir.y * widthB), uzB = (float) (uDir.z * widthB);
        float vxA = (float) (vDir.x * widthA), vyA = (float) (vDir.y * widthA), vzA = (float) (vDir.z * widthA);
        float vxB = (float) (vDir.x * widthB), vyB = (float) (vDir.y * widthB), vzB = (float) (vDir.z * widthB);

        quadGrad(vc, mat,
                ax - uxA, ay - uyA, az - uzA, rA, gA, bA, alphaA,
                ax + uxA, ay + uyA, az + uzA, rA, gA, bA, alphaA,
                bx + uxB, by + uyB, bz + uzB, rB, gB, bB, alphaB,
                bx - uxB, by - uyB, bz - uzB, rB, gB, bB, alphaB,
                doubleSided);

        quadGrad(vc, mat,
                ax - vxA, ay - vyA, az - vzA, rA, gA, bA, alphaA,
                ax + vxA, ay + vyA, az + vzA, rA, gA, bA, alphaA,
                bx + vxB, by + vyB, bz + vzB, rB, gB, bB, alphaB,
                bx - vxB, by - vyB, bz - vzB, rB, gB, bB, alphaB,
                doubleSided);
    }

    /**
     * Draws a flat glowing annular ring in the plane defined by orthogonal unit vectors axisU & axisV.
     */
    static void drawRing(VertexConsumer vc, Matrix4f mat, Vec3 camPos, Vec3 center,
                         Vec3 axisU, Vec3 axisV, float innerR, float outerR, int segments,
                         int r, int g, int b, int alpha, boolean doubleSided) {
        if (outerR <= innerR || alpha <= 1) return;
        double cx = center.x - camPos.x, cy = center.y - camPos.y, cz = center.z - camPos.z;
        double step = (Math.PI * 2.0) / segments;
        for (int i = 0; i < segments; i++) {
            double a0 = i * step;
            double a1 = (i + 1) * step;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);

            double dx0 = axisU.x * c0 + axisV.x * s0;
            double dy0 = axisU.y * c0 + axisV.y * s0;
            double dz0 = axisU.z * c0 + axisV.z * s0;

            double dx1 = axisU.x * c1 + axisV.x * s1;
            double dy1 = axisU.y * c1 + axisV.y * s1;
            double dz1 = axisU.z * c1 + axisV.z * s1;

            quad(vc, mat,
                    (float) (cx + dx0 * innerR), (float) (cy + dy0 * innerR), (float) (cz + dz0 * innerR),
                    (float) (cx + dx0 * outerR), (float) (cy + dy0 * outerR), (float) (cz + dz0 * outerR),
                    (float) (cx + dx1 * outerR), (float) (cy + dy1 * outerR), (float) (cz + dz1 * outerR),
                    (float) (cx + dx1 * innerR), (float) (cy + dy1 * innerR), (float) (cz + dz1 * innerR),
                    r, g, b, alpha, doubleSided);
        }
    }

    /**
     * Draws a glowing horizontal ring with a soft vertical collar for dramatic visibility from ground level.
     */
    static void drawFlatAndVerticalRing(VertexConsumer vc, Matrix4f mat, Vec3 camPos, Vec3 center,
                                        float radius, float thickness, float height, int segments,
                                        int r, int g, int b, int alpha) {
        Vec3 u = new Vec3(1, 0, 0);
        Vec3 v = new Vec3(0, 0, 1);
        drawRing(vc, mat, camPos, center, u, v, Math.max(0.05F, radius - thickness), radius + thickness,
                segments, r, g, b, alpha, true);
        // Subtle vertical skirt fading upward
        double cx = center.x - camPos.x, cy = center.y - camPos.y, cz = center.z - camPos.z;
        double step = (Math.PI * 2.0) / segments;
        int topAlpha = Math.max(0, alpha / 4);
        for (int i = 0; i < segments; i++) {
            double a0 = i * step, a1 = (i + 1) * step;
            float x0 = (float) (cx + Math.cos(a0) * radius);
            float z0 = (float) (cz + Math.sin(a0) * radius);
            float x1 = (float) (cx + Math.cos(a1) * radius);
            float z1 = (float) (cz + Math.sin(a1) * radius);
            quadGrad(vc, mat,
                    x0, (float) cy, z0, r, g, b, alpha,
                    x1, (float) cy, z1, r, g, b, alpha,
                    x1, (float) (cy + height), z1, r, g, b, topAlpha,
                    x0, (float) (cy + height), z0, r, g, b, topAlpha,
                    true);
        }
    }

    /**
     * Draws a jagged horizontal crack ring (used for seismic/electric impacts).
     */
    static void drawJaggedRing(VertexConsumer vc, Matrix4f mat, Vec3 camPos, Vec3 center,
                               float radius, float thickness, float jitter, int segments, long seed,
                               int r, int g, int b, int alpha) {
        double cx = center.x - camPos.x, cy = center.y - camPos.y, cz = center.z - camPos.z;
        double step = (Math.PI * 2.0) / segments;
        Vec3 prev = null;
        Vec3 first = null;
        for (int i = 0; i < segments; i++) {
            double ang = i * step;
            float n = pseudoNoise(seed + i * 7919L);
            float rr = radius + n * jitter;
            Vec3 pt = new Vec3(
                    center.x + Math.cos(ang) * rr,
                    center.y + Math.abs(n) * 0.14F,
                    center.z + Math.sin(ang) * rr
            );
            if (prev != null) {
                drawCrossBeam(vc, mat, camPos, prev, pt, thickness, r, g, b, alpha, true);
            } else {
                first = pt;
            }
            prev = pt;
        }
        if (prev != null && first != null) {
            drawCrossBeam(vc, mat, camPos, prev, first, thickness, r, g, b, alpha, true);
        }
        // Subtle flat glow floor beneath cracks
        drawRing(vc, mat, camPos, new Vec3(cx + camPos.x, cy + camPos.y, cz + camPos.z),
                new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                Math.max(0.05F, radius - thickness * 3.0F), radius + thickness * 3.0F,
                segments, r, g, b, alpha / 3, true);
    }

    /**
     * Draws a translucent or additive UV sphere.
     */
    static void drawSphere(VertexConsumer vc, Matrix4f mat, Vec3 camPos, Vec3 center,
                           float radius, int stacks, int slices,
                           int r, int g, int b, int alpha, boolean doubleSided) {
        if (radius <= 0.02F || alpha <= 1) return;
        double cx = center.x - camPos.x, cy = center.y - camPos.y, cz = center.z - camPos.z;
        for (int i = 0; i < stacks; i++) {
            double phi0 = Math.PI * i / stacks - Math.PI * 0.5;
            double phi1 = Math.PI * (i + 1) / stacks - Math.PI * 0.5;
            double y0 = Math.sin(phi0) * radius, r0 = Math.cos(phi0) * radius;
            double y1 = Math.sin(phi1) * radius, r1 = Math.cos(phi1) * radius;
            for (int j = 0; j < slices; j++) {
                double t0 = Math.PI * 2.0 * j / slices;
                double t1 = Math.PI * 2.0 * (j + 1) / slices;
                double c0 = Math.cos(t0), s0 = Math.sin(t0);
                double c1 = Math.cos(t1), s1 = Math.sin(t1);
                quad(vc, mat,
                        (float) (cx + c0 * r0), (float) (cy + y0), (float) (cz + s0 * r0),
                        (float) (cx + c1 * r0), (float) (cy + y0), (float) (cz + s1 * r0),
                        (float) (cx + c1 * r1), (float) (cy + y1), (float) (cz + s1 * r1),
                        (float) (cx + c0 * r1), (float) (cy + y1), (float) (cz + s0 * r1),
                        r, g, b, alpha, doubleSided);
            }
        }
    }

    /**
     * Draws a glowing energy dome wireframe using rotating hexagonal/lat-lon ribs.
     */
    static void drawDomeWireframe(VertexConsumer vc, Matrix4f mat, Vec3 camPos, Vec3 center,
                                  float radius, float spinRad, float ribThickness, int ribs,
                                  int r, int g, int b, int alpha) {
        for (int lat = 1; lat <= 3; lat++) {
            double phi = (Math.PI * 0.48) * (lat / 3.5);
            float y = (float) (Math.sin(phi) * radius);
            float rr = (float) (Math.cos(phi) * radius);
            Vec3 cUp = center.add(0, y, 0);
            Vec3 cDn = center.add(0, -y, 0);
            drawRing(vc, mat, camPos, cUp, new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                    rr - ribThickness, rr + ribThickness, ribs * 2, r, g, b, alpha, true);
            drawRing(vc, mat, camPos, cDn, new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                    rr - ribThickness, rr + ribThickness, ribs * 2, r, g, b, alpha, true);
        }
        // Hexagonal meridian bands
        int segs = 8;
        for (int i = 0; i < ribs; i++) {
            double ang = spinRad + (Math.PI * 2.0 * i) / ribs;
            double cos = Math.cos(ang), sin = Math.sin(ang);
            Vec3 prev = null;
            for (int s = 0; s <= segs; s++) {
                double phi = -Math.PI * 0.42 + (Math.PI * 0.84 * s) / segs;
                double offset = (s % 2 == 0) ? 0.0 : (Math.PI / ribs) * 0.38;
                double px = Math.cos(ang + offset) * Math.cos(phi) * radius;
                double pz = Math.sin(ang + offset) * Math.cos(phi) * radius;
                double py = Math.sin(phi) * radius;
                Vec3 pt = new Vec3(center.x + px, center.y + py, center.z + pz);
                if (prev != null) {
                    drawCrossBeam(vc, mat, camPos, prev, pt, ribThickness, r, g, b, alpha, true);
                }
                prev = pt;
            }
            // Extra faint diagonal hex cross-tie near equator
            Vec3 eq0 = new Vec3(center.x + cos * radius, center.y, center.z + sin * radius);
            double ang2 = ang + (Math.PI * 2.0) / ribs;
            Vec3 eq1 = new Vec3(center.x + Math.cos(ang2) * radius, center.y, center.z + Math.sin(ang2) * radius);
            drawCrossBeam(vc, mat, camPos, eq0, eq1, ribThickness * 0.8F, r, g, b, alpha, true);
        }
    }

    /**
     * Draws a spinning helical energy strand wrapping from a to b.
     */
    static void drawHelix(VertexConsumer vc, Matrix4f mat, Vec3 camPos,
                          Vec3 a, Vec3 b, float helixRadius, float strandWidth,
                          float turns, float phaseRad, int steps,
                          int r, int g, int bCol, int alpha) {
        Vec3 diff = b.subtract(a);
        double len = diff.length();
        if (len < 0.1) return;
        Vec3 dir = diff.scale(1.0 / len);
        Vec3 u = perpAny(dir);
        Vec3 v = dir.cross(u).normalize();

        Vec3 prev = null;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double ang = phaseRad + t * turns * Math.PI * 2.0;
            Vec3 base = a.add(diff.scale(t));
            Vec3 pt = base.add(u.scale(Math.cos(ang) * helixRadius)).add(v.scale(Math.sin(ang) * helixRadius));
            if (prev != null) {
                drawCrossBeam(vc, mat, camPos, prev, pt, strandWidth, r, g, bCol, alpha, true);
            }
            prev = pt;
        }
    }

    /**
     * Draws a wide curved sweep/slash ribbon arc centered at origin in plane (forward, right).
     */
    static void drawSweepArc(VertexConsumer vc, Matrix4f mat, Vec3 camPos, Vec3 center,
                             Vec3 forward, Vec3 right, float radius, float width,
                             float arcSpanRad, float sweepOffsetRad, int segments,
                             int r, int g, int b, int alpha) {
        double cx = center.x - camPos.x, cy = center.y - camPos.y, cz = center.z - camPos.z;
        double start = -arcSpanRad * 0.5 + sweepOffsetRad;
        for (int i = 0; i < segments; i++) {
            float t0 = (float) i / segments;
            float t1 = (float) (i + 1) / segments;
            double a0 = start + arcSpanRad * t0;
            double a1 = start + arcSpanRad * t1;
            float fade0 = (float) Math.sin(t0 * Math.PI);
            float fade1 = (float) Math.sin(t1 * Math.PI);
            float w0 = width * fade0;
            float w1 = width * fade1;

            Vec3 d0 = forward.scale(Math.cos(a0)).add(right.scale(Math.sin(a0)));
            Vec3 d1 = forward.scale(Math.cos(a1)).add(right.scale(Math.sin(a1)));

            quadGrad(vc, mat,
                    (float) (cx + d0.x * (radius - w0)), (float) (cy + d0.y * (radius - w0)), (float) (cz + d0.z * (radius - w0)),
                    r, g, b, clampAlpha((alpha / 255.0F) * fade0 * 0.35F),
                    (float) (cx + d0.x * (radius + w0)), (float) (cy + d0.y * (radius + w0)), (float) (cz + d0.z * (radius + w0)),
                    r, g, b, clampAlpha((alpha / 255.0F) * fade0),
                    (float) (cx + d1.x * (radius + w1)), (float) (cy + d1.y * (radius + w1)), (float) (cz + d1.z * (radius + w1)),
                    r, g, b, clampAlpha((alpha / 255.0F) * fade1),
                    (float) (cx + d1.x * (radius - w1)), (float) (cy + d1.y * (radius - w1)), (float) (cz + d1.z * (radius - w1)),
                    r, g, b, clampAlpha((alpha / 255.0F) * fade1 * 0.35F),
                    true);
        }
    }

    /**
     * Draws an axis-aligned 3D octahedron flare / muzzle star burst at pos.
     */
    static void drawFlareStar(VertexConsumer vc, Matrix4f mat, Vec3 camPos, Vec3 pos,
                              float radius, int r, int g, int b, int alpha) {
        drawCrossBeam(vc, mat, camPos, pos.subtract(radius, 0, 0), pos.add(radius, 0, 0), radius * 0.22F, r, g, b, alpha, true);
        drawCrossBeam(vc, mat, camPos, pos.subtract(0, radius, 0), pos.add(0, radius, 0), radius * 0.22F, r, g, b, alpha, true);
        drawCrossBeam(vc, mat, camPos, pos.subtract(0, 0, radius), pos.add(0, 0, radius), radius * 0.22F, r, g, b, alpha, true);
    }

    /** Deterministic signed noise in [-1, 1]. */
    static float pseudoNoise(long seed) {
        long x = seed;
        x ^= (x << 13);
        x ^= (x >>> 7);
        x ^= (x << 17);
        return ((x & 0xFFFF) / 32767.5F) - 1.0F;
    }
}
