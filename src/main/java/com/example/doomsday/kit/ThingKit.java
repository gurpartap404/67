package com.example.doomsday.kit;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.network.SpawnVfxS2C;
import com.example.doomsday.network.VfxType;
import com.example.doomsday.power.Ability;
import com.example.doomsday.power.AbilitySlot;
import com.example.doomsday.power.HeroKit;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ThingKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("the_thing");

    private static final Identifier MAX_HP_ID = DoomsdayHeroes.id("thing_max_hp");
    private static final Identifier ARMOR_ID = DoomsdayHeroes.id("thing_armor");
    private static final Identifier KB_RES_ID = DoomsdayHeroes.id("thing_kb_res");

    private final Map<UUID, ChargeState> charges = new HashMap<>();

    private final Ability primary = new ClobberinSlam();
    private final Ability secondary = new BoulderCharge();
    private final Ability tertiary = new Unbreakable();
    private final Ability quaternary = new Earthquake();

    @Override
    public Identifier id() { return ID; }

    @Override
    public Ability ability(AbilitySlot slot) {
        return switch (slot) {
            case PRIMARY -> primary;
            case SECONDARY -> secondary;
            case TERTIARY -> tertiary;
            case QUATERNARY -> quaternary;
        };
    }

    @Override
    public void onEquip(ServerPlayer player) {
        AttributeInstance maxHp = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null && !maxHp.hasModifier(MAX_HP_ID)) {
            maxHp.addTransientModifier(new AttributeModifier(MAX_HP_ID, 20.0, AttributeModifier.Operation.ADD_VALUE));
            player.heal(20.0F);
        }
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null && !armor.hasModifier(ARMOR_ID)) {
            armor.addTransientModifier(new AttributeModifier(ARMOR_ID, 12.0, AttributeModifier.Operation.ADD_VALUE));
        }
        AttributeInstance kbRes = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbRes != null && !kbRes.hasModifier(KB_RES_ID)) {
            kbRes.addTransientModifier(new AttributeModifier(KB_RES_ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onRemove(ServerPlayer player) {
        AttributeInstance maxHp = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) maxHp.removeModifier(MAX_HP_ID);
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(ARMOR_ID);
        AttributeInstance kbRes = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbRes != null) kbRes.removeModifier(KB_RES_ID);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        charges.remove(player.getUUID());
    }

    @Override
    public void tick(ServerPlayer player) {
        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.HASTE, 60, 1, true, false, true)); // Haste II
        }

        UUID uuid = player.getUUID();
        ChargeState charge = charges.get(uuid);
        if (charge != null) {
            charge.remainingTicks--;
            ServerLevel level = player.level();
            player.setDeltaMovement(charge.dir.x * 1.9, Math.min(player.getDeltaMovement().y, 0.2), charge.dir.z * 1.9);
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.5, player.getZ(), 8, 0.6, 0.4, 0.6, 0.08);

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(2.0), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, 35.0F * charge.power);
                knockbackFrom(victim, player.position(), 1.75, 0.72);
            }
            if (charge.remainingTicks <= 0) charges.remove(uuid);
        }
    }

    private static void spawnDustRing(ServerLevel level, Vec3 center, double radius, int points) {
        SpawnVfxS2C.broadcastPoint(level, VfxType.SEISMIC_CRACK_RING, center,
                (float) radius, 0xFFFF962B, 16, 0.0F);
    }

    private static void hurtMagicIgnoreInvuln(ServerLevel level, LivingEntity victim, ServerPlayer caster, float damage) {
        int saved = victim.invulnerableTime;
        victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), damage);
        victim.invulnerableTime = Math.max(saved, victim.invulnerableTime);
    }

    private static void knockbackFrom(LivingEntity victim, Vec3 origin, double horizontal, double vertical) {
        Vec3 diff = victim.position().subtract(origin);
        Vec3 flat = new Vec3(diff.x, 0, diff.z);
        Vec3 dir = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : new Vec3(1, 0, 0);
        victim.setDeltaMovement(dir.x * horizontal, Math.max(victim.getDeltaMovement().y, vertical), dir.z * horizontal);
        victim.hurtMarked = true;
        if (victim instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        }
    }

    private static final class ChargeState {
        int remainingTicks;
        final Vec3 dir;
        final float power;

        ChargeState(int remainingTicks, Vec3 dir, float power) {
            this.remainingTicks = remainingTicks;
            this.dir = dir;
            this.power = power;
        }
    }

    /** R — Clobberin' Slam: heavy ground slam dealing 45 AoE damage + launching mobs high. */
    private static class ClobberinSlam implements Ability {
        private static final double RADIUS = 6.5;

        public Identifier id() { return DoomsdayHeroes.id("thing_slam"); }
        public int cooldownTicks() { return 40; }
        public int energyCost() { return 20; }
        public int instabilityGain() { return 18; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 center = player.position();
            SpawnVfxS2C.broadcastPoint(level, VfxType.SEISMIC_CRACK_RING, center.add(0, 0.12, 0),
                    (float) RADIUS, 0xFFFF8C20, 18, 0.45F);
            level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5, center.z, 5, 1.8, 0.4, 1.8, 0.0);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9F, 0.65F);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85F, 0.8F);

            float damage = 45.0F * power;
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(RADIUS), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, damage);
                knockbackFrom(victim, center, 1.4, 1.15);
            }
            return true;
        }
    }

    /** G — Boulder Charge: unstoppable bull rush slamming aside & dealing 35 dmg to anything in path. */
    private class BoulderCharge implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("thing_charge"); }
        public int cooldownTicks() { return 65; }
        public int energyCost() { return 25; }
        public int instabilityGain() { return 18; }

        public boolean activate(ServerPlayer player, float power) {
            Vec3 flatLook = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
            Vec3 dir = flatLook.lengthSqr() > 1.0E-4 ? flatLook.normalize() : new Vec3(0, 0, 1);
            charges.put(player.getUUID(), new ChargeState(16, dir, power));
            SpawnVfxS2C.broadcastPoint(player.level(), VfxType.SEISMIC_CRACK_RING,
                    player.position().add(0, 0.12, 0), 3.6F, 0xFFFF9A2E, 14, 0.25F);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 0.85F);
            return true;
        }
    }

    /** V — Unbreakable: 10s Resistance IV + Strength III + regeneration burst. */
    private static class Unbreakable implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("thing_unbreakable"); }
        public int cooldownTicks() { return 180; }
        public int energyCost() { return 30; }
        public int instabilityGain() { return 16; }

        public boolean activate(ServerPlayer player, float power) {
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 3));   // Resistance IV
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 2));     // Strength III
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 2)); // Regeneration III burst
            spawnDustRing(player.level(), player.position().add(0, 0.2, 0), 3.2, 20);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9F, 1.15F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.unbreakable_active"), true);
            return true;
        }
    }

    /** C — Earthquake: massive 12-block seismic ground-pound dealing 80 damage & tossing mobs violently upward. */
    private static class Earthquake implements Ability {
        private static final double RADIUS = 12.0;

        public Identifier id() { return DoomsdayHeroes.id("thing_earthquake"); }
        public int cooldownTicks() { return 170; }
        public int energyCost() { return 45; }
        public int instabilityGain() { return 30; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 center = player.position();
            SpawnVfxS2C.broadcastPoint(level, VfxType.SEISMIC_CRACK_RING, center.add(0, 0.14, 0),
                    (float) RADIUS, 0xFFFF8618, 24, 0.95F);
            SpawnVfxS2C.broadcastPoint(level, VfxType.SEISMIC_CRACK_RING, center.add(0, 0.24, 0),
                    (float) (RADIUS * 0.62), 0xFFFFCC4D, 18, 0.0F);
            level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5, center.z, 10, 4.5, 0.8, 4.5, 0.0);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0F, 0.5F);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.55F);

            float damage = 80.0F * power; // 80 base, 120 at 60+ instability
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(RADIUS), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, damage);
                knockbackFrom(victim, center, 1.6, 1.35);
            }
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.earthquake_active"), true);
            return true;
        }
    }
}
