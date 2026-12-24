package com.example.doomsday.kit;

import com.example.doomsday.DoomsdayHeroes;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DoomKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("doom");

    private static final Identifier ARMOR_MOD_ID = DoomsdayHeroes.id("doom_armor");
    private static final Identifier KB_RES_MOD_ID = DoomsdayHeroes.id("doom_kb_res");

    private final Map<UUID, Integer> shieldTicks = new HashMap<>();
    private final Map<UUID, BarrageState> barrages = new HashMap<>();

    private final Ability primary = new ArcaneRepulsor();
    private final Ability secondary = new DoombotShield();
    private final Ability tertiary = new LatverianBarrage();

    @Override
    public Identifier id() { return ID; }

    @Override
    public Ability ability(AbilitySlot slot) {
        return switch (slot) {
            case PRIMARY -> primary;
            case SECONDARY -> secondary;
            case TERTIARY -> tertiary;
        };
    }

    @Override
    public void onEquip(ServerPlayer player) {
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null && !armor.hasModifier(ARMOR_MOD_ID)) {
            armor.addTransientModifier(new AttributeModifier(ARMOR_MOD_ID, 8.0, AttributeModifier.Operation.ADD_VALUE));
        }
        AttributeInstance kbRes = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbRes != null && !kbRes.hasModifier(KB_RES_MOD_ID)) {
            kbRes.addTransientModifier(new AttributeModifier(KB_RES_MOD_ID, 0.5, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onRemove(ServerPlayer player) {
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(ARMOR_MOD_ID);
        AttributeInstance kbRes = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbRes != null) kbRes.removeModifier(KB_RES_MOD_ID);

        UUID uuid = player.getUUID();
        shieldTicks.remove(uuid);
        barrages.remove(uuid);
    }

    @Override
    public boolean allowDamage(ServerPlayer player, DamageSource source, float amount) {
        // Mild fire resistance: negate half of fire/burn hits
        if (source.is(DamageTypeTags.IS_FIRE) && player.tickCount % 2 == 0) {
            return false;
        }
        return true;
    }

    @Override
    public void afterDamage(ServerPlayer player, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
        if (!shieldTicks.containsKey(player.getUUID())) return;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == player || !attacker.isAlive()) return;

        ServerLevel level = player.level();
        knockbackFrom(attacker, player.position(), 1.35, 0.42);
        hurtMagicIgnoreInvuln(level, attacker, player, 4.0F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                attacker.getX(), attacker.getY() + 1.0, attacker.getZ(),
                10, 0.4, 0.4, 0.4, 0.12);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getY() + 1.0, player.getZ(),
                8, 0.5, 0.5, 0.5, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.85F, 0.85F);
    }

    @Override
    public void tick(ServerPlayer player) {
        // Mild fire resistance: extinguish faster
        int fireTicks = player.getRemainingFireTicks();
        if (fireTicks > 0 && player.tickCount % 2 == 0) {
            player.setRemainingFireTicks(Math.max(0, fireTicks - 2));
        }

        UUID uuid = player.getUUID();
        ServerLevel level = player.level();

        Integer shield = shieldTicks.get(uuid);
        if (shield != null) {
            if (shield % 6 == 0) {
                spawnGreenRing(level, player.position().add(0, 0.9, 0), 1.4, 10);
            }
            if (shield <= 1) shieldTicks.remove(uuid);
            else shieldTicks.put(uuid, shield - 1);
        }

        BarrageState barrage = barrages.get(uuid);
        if (barrage != null) {
            barrage.ticks++;
            if (barrage.ticks == 4) {
                fireBarrageBlast(player, level, 0.0, barrage.power);
            } else if (barrage.ticks >= 8) {
                fireBarrageBlast(player, level, 10.0, barrage.power);
                barrages.remove(uuid);
            }
        }
    }

    private static void fireBarrageBlast(ServerPlayer player, ServerLevel level, double yawOffsetDeg, float power) {
        Vec3 start = player.getEyePosition();
        Vec3 dir = rotateYaw(player.getLookAngle(), Math.toRadians(yawOffsetDeg)).normalize();
        double range = 36.0;
        Vec3 end = start.add(dir.scale(range));

        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, start, end,
                new AABB(start, end).inflate(1.0),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                start.distanceToSqr(end));
        Vec3 impact = entity != null ? entity.getEntity().position().add(0, 0.6, 0) : end;

        spawnBeam(level, start.add(dir.scale(0.8)), impact, true);
        level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 2, 0.4, 0.4, 0.4, 0.0);
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 14, 0.7, 0.6, 0.7, 0.08);
        level.sendParticles(ParticleTypes.WITCH, impact.x, impact.y, impact.z, 12, 0.6, 0.6, 0.6, 0.08);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.65F, 1.25F);
        level.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F, 1.3F);

        float damage = 10.0F * power;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(impact, impact).inflate(2.8), e -> e != player && e.isAlive())) {
            hurtMagicIgnoreInvuln(level, victim, player, damage);
            victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), 80)); // 4s ignite
            victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
            knockbackFrom(victim, impact, 0.75, 0.3);
        }
    }

    private static Vec3 rotateYaw(Vec3 vec, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(vec.x * cos - vec.z * sin, vec.y, vec.x * sin + vec.z * cos);
    }

    private static void spawnBeam(ServerLevel level, Vec3 from, Vec3 to, boolean barrage) {
        Vec3 diff = to.subtract(from);
        double dist = Math.min(diff.length(), 42.0);
        int steps = Math.max(4, (int) (dist * 1.6));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double x = from.x + diff.x * t;
            double y = from.y + diff.y * t;
            double z = from.z + diff.z * t;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 1, 0.04, 0.04, 0.04, 0.0);
            if (i % 2 == 0) {
                level.sendParticles(barrage ? ParticleTypes.FLAME : ParticleTypes.WITCH,
                        x, y, z, 1, 0.03, 0.03, 0.03, 0.0);
            }
        }
    }

    private static void spawnGreenRing(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0 * i) / points;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    center.x + Math.cos(angle) * radius,
                    center.y,
                    center.z + Math.sin(angle) * radius,
                    1, 0.04, 0.08, 0.04, 0.0);
        }
    }

    private static void hurtMagicIgnoreInvuln(ServerLevel level, LivingEntity victim, ServerPlayer caster, float damage) {
        int savedInvuln = victim.invulnerableTime;
        victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), damage);
        victim.invulnerableTime = Math.max(savedInvuln, victim.invulnerableTime);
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

    private static final class BarrageState {
        int ticks;
        final float power;

        BarrageState(float power) {
            this.power = power;
        }
    }

    /** R — Arcane Repulsor: green eldritch-tech bolt dealing magic + minor explosion AoE damage. */
    private static class ArcaneRepulsor implements Ability {
        private static final double RANGE = 40.0, EXPLOSION_RADIUS = 3.0;

        public Identifier id() { return DoomsdayHeroes.id("doom_repulsor"); }
        public int cooldownTicks() { return 40; }
        public int energyCost() { return 20; }
        public int instabilityGain() { return 20; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 start = player.getEyePosition();
            HitResult block = player.pick(RANGE, 1.0F, false);
            Vec3 end = block.getType() == HitResult.Type.MISS
                    ? start.add(player.getLookAngle().scale(RANGE)) : block.getLocation();

            EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, start, end,
                    new AABB(start, end).inflate(1.0),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    start.distanceToSqr(end));
            Vec3 impact = entity != null ? entity.getEntity().position().add(0, 0.7, 0) : end;

            spawnBeam(level, start.add(player.getLookAngle().scale(0.8)), impact, false);
            level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 2, 0.3, 0.3, 0.3, 0.0);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, impact.x, impact.y, impact.z, 18, 0.8, 0.7, 0.8, 0.12);
            level.sendParticles(ParticleTypes.SMOKE, impact.x, impact.y, impact.z, 10, 0.5, 0.4, 0.5, 0.06);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 1.1F);
            level.playSound(null, impact.x, impact.y, impact.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.65F, 1.25F);

            LivingEntity direct = entity != null && entity.getEntity() instanceof LivingEntity le ? le : null;
            if (direct != null && direct.isAlive()) {
                direct.hurtServer(level, level.damageSources().indirectMagic(player, player), 16.0F * power);
                knockbackFrom(direct, start, 0.8, 0.28);
            }

            float splash = 10.0F * power;
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(impact, impact).inflate(EXPLOSION_RADIUS), e -> e != player && e != direct && e.isAlive())) {
                victim.hurtServer(level, level.damageSources().indirectMagic(player, player), splash);
                knockbackFrom(victim, impact, 0.75, 0.3);
            }
            return true;
        }
    }

    /** G — Doombot Shield: Absorption + Resistance barrier that blasts nearby attackers back. */
    private class DoombotShield implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("doom_shield"); }
        public int cooldownTicks() { return 160; }
        public int energyCost() { return 30; }
        public int instabilityGain() { return 15; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            shieldTicks.put(player.getUUID(), 120); // 6s reactive barrier

            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 2)); // 12 absorption HP
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 1)); // 40% damage reduction

            Vec3 center = player.position();
            spawnGreenRing(level, center.add(0, 0.8, 0), 3.0, 22);
            level.sendParticles(ParticleTypes.WITCH, center.x, center.y + 1.0, center.z, 18, 1.1, 0.7, 1.1, 0.12);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.15F);

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(4.5), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, 6.0F * power);
                knockbackFrom(victim, center, 1.45, 0.45);
            }

            player.displayClientMessage(Component.translatable("message.doomsdayheroes.doom_shield_active"), true);
            return true;
        }
    }

    /** V — Latverian Barrage: 3 rapid spread energy blasts that ignite and Wither enemies. */
    private class LatverianBarrage implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("doom_barrage"); }
        public int cooldownTicks() { return 140; }
        public int energyCost() { return 35; }
        public int instabilityGain() { return 25; }

        public boolean activate(ServerPlayer player, float power) {
            fireBarrageBlast(player, player.level(), -10.0, power);
            barrages.put(player.getUUID(), new BarrageState(power));
            return true;
        }
    }
}
