package com.example.doomsday.network;

/**
 * Procedural 3D VFX types rendered client-side by the custom VFX engine.
 * Ordinal values are serialized as a single byte in SpawnVfxS2C.
 */
public enum VfxType {
    /** Jagged 3D branching lightning bolt from (x1,y1,z1) down/toward (x2,y2,z2). */
    LIGHTNING_BOLT,
    /** Expanding horizontal electric scorch/shockwave ring at (x1,y1,z1). */
    LIGHTNING_RING,
    /** Continuous thick emerald-green laser beam with spinning helical outer strand. */
    GREEN_LASER_BEAM,
    /** Rotating translucent hexagonal energy dome barrier tracking entityId. */
    HEX_DOME,
    /** Expanding green arcane shockwave ring at (x1,y1,z1). */
    GREEN_SHOCKWAVE,
    /** Crisp cyan-white plasma beam with expanding concentric pulse rings. */
    PLASMA_BEAM,
    /** Glowing cone flare / exhaust trail anchored at (x1,y1,z1) pointing toward (x2,y2,z2). */
    THRUSTER_FLARE,
    /** Glowing ember/smoke ribbon curving from (x1,y1,z1) to (x2,y2,z2). */
    MISSILE_RIBBON,
    /** Multi-layered orange-to-white expanding solar blast sphere at (x1,y1,z1). */
    SOLAR_BLAST,
    /** Expanding fiery orange-gold shockwave ring at (x1,y1,z1). */
    SOLAR_RING,
    /** Crisp blue/white kinetic air-ring shockwave oriented along (x2-x1,y2-y1,z2-z1) or horizontal. */
    KINETIC_RING,
    /** Translucent shimmering pale-cyan force bubble tracking entityId. */
    FORCE_BUBBLE,
    /** Expanding curved directional sonic/psionic wave from (x1,y1,z1) toward (x2,y2,z2). */
    SONIC_WAVE,
    /** Imploding violet-cyan rings pulling inward before snapping outward at (x1,y1,z1). */
    GRAVITY_IMPLOSION,
    /** 3D stretched elastic tether/arm line linking entityId (or p1) to (x2,y2,z2). */
    ELASTIC_TETHER,
    /** Wide sweeping curved white/blue motion arc from (x1,y1,z1) facing (x2,y2,z2). */
    SWEEP_ARC,
    /** Heavy jagged orange/amber seismic crack rings radiating across ground at (x1,y1,z1). */
    SEISMIC_CRACK_RING,
    /** Crisp radial spark burst at (x1,y1,z1) with ARGB color. */
    IMPACT_SPARK_BURST,
    /** Pure camera screen shake impulse without extra geometry. */
    SCREEN_SHAKE,
    /** Tall vertical glowing crime/waypoint beacon pillar with pulsing ground ring at (x1,y1,z1). */
    BEACON_PING,
    /** Lightweight ambient skyline ship/traffic light streak gliding from (x1,y1,z1) to (x2,y2,z2). */
    SKY_TRAFFIC_STREAK;

    private static final VfxType[] VALUES = values();

    public static VfxType byId(int id) {
        if (id < 0 || id >= VALUES.length) return IMPACT_SPARK_BURST;
        return VALUES[id];
    }
}
