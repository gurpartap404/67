package com.example.doomsday.client;

import com.example.doomsday.power.AbilitySlot;
import net.minecraft.resources.Identifier;

/**
 * Shared Fisk-style hero color themes and ability translation keys used by
 * PowerHud, suit-up banners, and PowerMenuScreen cards.
 */
final class HeroTheme {
    final int accent;
    final int secondary;
    final int darkTint;
    final String badge;
    final String primaryKey;
    final String secondaryKey;
    final String tertiaryKey;
    final String quaternaryKey;

    private HeroTheme(int accent, int secondary, int darkTint, String badge,
                      String primaryKey, String secondaryKey, String tertiaryKey, String quaternaryKey) {
        this.accent = accent;
        this.secondary = secondary;
        this.darkTint = darkTint;
        this.badge = badge;
        this.primaryKey = primaryKey;
        this.secondaryKey = secondaryKey;
        this.tertiaryKey = tertiaryKey;
        this.quaternaryKey = quaternaryKey;
    }

    String abilityKey(AbilitySlot slot) {
        return switch (slot) {
            case PRIMARY -> primaryKey;
            case SECONDARY -> secondaryKey;
            case TERTIARY -> tertiaryKey;
            case QUATERNARY -> quaternaryKey;
        };
    }

    private static final HeroTheme DEFAULT = new HeroTheme(
            0xFF66D8FF, 0xFFB8F2FF, 0xCC0D141C, "DH",
            "key.doomsdayheroes.primary", "key.doomsdayheroes.secondary",
            "key.doomsdayheroes.tertiary", "key.doomsdayheroes.quaternary");

    private static final HeroTheme THOR = new HeroTheme(
            0xFF4CC4FF, 0xFFD9F5FF, 0xCC0A1828, "TH",
            "ability.doomsdayheroes.thor_lightning", "ability.doomsdayheroes.thor_leap",
            "ability.doomsdayheroes.thor_stormcall", "ability.doomsdayheroes.thor_godblast");

    private static final HeroTheme DOOM = new HeroTheme(
            0xFF2EFF70, 0xFFC5FFD6, 0xCC091E12, "DD",
            "ability.doomsdayheroes.doom_repulsor", "ability.doomsdayheroes.doom_shield",
            "ability.doomsdayheroes.doom_barrage", "ability.doomsdayheroes.doom_cataclysm");

    private static final HeroTheme IRON_MAN = new HeroTheme(
            0xFF3BE8FF, 0xFFFF4638, 0xCC1E0E10, "IM",
            "ability.doomsdayheroes.iron_repulsor", "ability.doomsdayheroes.iron_thrusters",
            "ability.doomsdayheroes.iron_missiles", "ability.doomsdayheroes.iron_unibeam");

    private static final HeroTheme CAP = new HeroTheme(
            0xFF4D94FF, 0xFFFF4B4B, 0xCC0C172B, "CA",
            "ability.doomsdayheroes.cap_shield_bash", "ability.doomsdayheroes.cap_ricochet",
            "ability.doomsdayheroes.cap_leap", "ability.doomsdayheroes.cap_rally");

    private static final HeroTheme TORCH = new HeroTheme(
            0xFFFF6E1A, 0xFFFFD84D, 0xCC241008, "HT",
            "ability.doomsdayheroes.torch_fireball", "ability.doomsdayheroes.torch_dash",
            "ability.doomsdayheroes.torch_shield", "ability.doomsdayheroes.torch_supernova");

    private static final HeroTheme INVISIBLE = new HeroTheme(
            0xFF98F2FF, 0xFFD1B3FF, 0xCC0E1A24, "IW",
            "ability.doomsdayheroes.psionic_wave", "ability.doomsdayheroes.psionic_vanish",
            "ability.doomsdayheroes.psionic_dome", "ability.doomsdayheroes.psionic_crush");

    private static final HeroTheme FANTASTIC = new HeroTheme(
            0xFF3D95FF, 0xFFEAF4FF, 0xCC0C1728, "MF",
            "ability.doomsdayheroes.elastic_grapple", "ability.doomsdayheroes.elastic_sweep",
            "ability.doomsdayheroes.elastic_tangle", "ability.doomsdayheroes.elastic_fist_slam");

    private static final HeroTheme THING = new HeroTheme(
            0xFFFF962B, 0xFFFFD275, 0xCC22150A, "TT",
            "ability.doomsdayheroes.thing_slam", "ability.doomsdayheroes.thing_charge",
            "ability.doomsdayheroes.thing_unbreakable", "ability.doomsdayheroes.thing_earthquake");

    private static final HeroTheme SPIDER_MAN = new HeroTheme(
            0xFFE62429, 0xFF2B6BFF, 0xCC1E0A0E, "SM",
            "ability.doomsdayheroes.spider_web_zip", "ability.doomsdayheroes.spider_web_snare",
            "ability.doomsdayheroes.spider_sense_dodge", "ability.doomsdayheroes.spider_black_eye_surge");

    private static final HeroTheme SCARLET_WITCH = new HeroTheme(
            0xFFFF1F4B, 0xFFFF8DA1, 0xCC24060E, "SW",
            "ability.doomsdayheroes.scarlet_chaos_beam", "ability.doomsdayheroes.scarlet_telekinetic_slam",
            "ability.doomsdayheroes.scarlet_hex_shield", "ability.doomsdayheroes.scarlet_reality_collapse");

    static HeroTheme of(Identifier kitId) {
        if (kitId == null) return DEFAULT;
        return switch (kitId.getPath()) {
            case "thor" -> THOR;
            case "doom" -> DOOM;
            case "iron_man" -> IRON_MAN;
            case "captain_america" -> CAP;
            case "human_torch" -> TORCH;
            case "invisible_woman" -> INVISIBLE;
            case "mr_fantastic" -> FANTASTIC;
            case "the_thing" -> THING;
            case "spider_man" -> SPIDER_MAN;
            case "scarlet_witch" -> SCARLET_WITCH;
            default -> DEFAULT;
        };
    }

    static int withAlpha(int argb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    static int lerpColor(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int aa = (a >>> 24) & 0xFF, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int ra = Math.round(aa + (ba - aa) * t);
        int rr = Math.round(ar + (br - ar) * t);
        int rg = Math.round(ag + (bg - ag) * t);
        int rb = Math.round(ab + (bb - ab) * t);
        return (ra << 24) | (rr << 16) | (rg << 8) | rb;
    }
}
