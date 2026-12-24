package com.example.doomsday.kit;

import com.example.doomsday.DoomsdayHeroes;
import com.example.doomsday.item.ModItems;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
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

    private final Map<UUID, ShieldState> shields = new HashMap<>();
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
            armor.addTransientModifier(new AttributeModifier(ARMOR_MOD_ID, 16.0, AttributeModifier.Operation.ADD_VALUE));
        }
        AttributeInstance kbRes = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbRes != null && !kbRes.hasModifier(KB_RES_MOD_ID)) {
            kbRes.addTransientModifier(new AttributeModifier(KB_RES_MOD_ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onRemove(ServerPlayer player) {
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(ARMOR_MOD_ID);
        AttributeInstance kbRes = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbRes != null) kbRes.removeModifier(KB_RES_MOD_ID);

        UUID uuid = player.getUUID();
        shields.remove(uuid);
        barrages.remove(uuid);
    }

    @Override
    public boolean allowDamage(ServerPlayer player, DamageSource source, float amount) {
        // Full Fire and Lava immunity
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return false;
        }
        return true;
    }

    @Override
    public void afterDamage(ServerPlayer player, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
        ShieldState shield = shields.get(player.getUUID());
        if (shield == null) return;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == player || !attacker.isAlive()) return;

        ServerLevel level = player.level();
        knockbackFrom(attacker, player.position(), 1.55, 0.5);
        hurtMagicIgnoreInvuln(level, attacker, player, 12.0F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                attacker.getX(), attacker.getY() + 1.0, attacker.getZ(),
                14, 0.45, 0.45, 0.45, 0.14);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getY() + 1.0, player.getZ(),
                10, 0.55, 0.55, 0.55, 0.12);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.9F, 0.85F);
    }

    @Override
    public void tick(ServerPlayer player) {
        // Full Fire/Lava immunity: immediately extinguish
        if (player.getRemainingFireTicks() > 0) {
            player.setRemainingFireTicks(0);
        }

        // Strength I & Speed I while wearing the Latverian Mask
        if (player.tickCount % 20 == 0 && player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.LATVERIAN_MASK)) {
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, true, false, true));
        }

        UUID uuid = player.getUUID();
        ServerLevel level = player.level();

        ShieldState shield = shields.get(uuid);
        if (shield != null) {
            shield.remainingTicks--;
            deflectProjectiles(player, level);

            if (shield.remainingTicks % 6 == 0) {
                spawnGreenRing(level, player.position().add(0, 0.9, 0), 1.65, 14);
            }
            if (shield.remainingTicks % 10 == 0) {
                pulseShieldShock(player, level, 12.0F);
            }
            if (shield.remainingTicks <= 0) {
                shields.remove(uuid);
            }
        }

        BarrageState barrage = barrages.get(uuid);
        if (barrage != null) {
            barrage.ticks++;
            // Staggered 5-blast wide arc: -20 (at 0t), -10 (3t), 0 (6t), +10 (9t), +20 (12t)
            if (barrage.ticks == 3) {
                fireBarrageBlast(player, level, -10.0, barrage.power);
            } else if (barrage.ticks == 6) {
                fireBarrageBlast(player, level, 0.0, barrage.power);
            } else if (barrage.ticks == 9) {
                fireBarrageBlast(player, level, 10.0, barrage.power);
            } else if (barrage.ticks >= 12) {
                fireBarrageBlast(player, level, 20.0, barrage.power);
                barrages.remove(uuid);
            }
        }
    }

    private static void pulseShieldShock(ServerPlayer player, ServerLevel level, float recoilDamage) {
        Vec3 center = player.position();
        boolean hitAny = false;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(3.8), e -> e != player && e.isAlive())) {
            hurtMagicIgnoreInvuln(level, victim, player, recoilDamage);
            knockbackFrom(victim, center, 1.45, 0.48);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    victim.getX(), victim.getY() + 1.0, victim.getZ(),
                    8, 0.35, 0.4, 0.35, 0.1);
            hitAny = true;
        }
        if (hitAny) {
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.65F, 1.35F);
        }
    }

    private static void deflectProjectiles(ServerPlayer player, ServerLevel level) {
        Vec3 center = player.position().add(0, 1.0, 0);
        for (Projectile proj : level.getEntitiesOfClass(Projectile.class,
                new AABB(center, center).inflate(3.2), p -> p.isAlive() && p.getOwner() != player)) {
            Vec3 toPlayer = center.subtract(proj.position());
            Vec3 vel = proj.getDeltaMovement();
            if (vel.lengthSqr() < 1.0E-4 || vel.dot(toPlayer) > 0) {
                Vec3 away = toPlayer.lengthSqr() > 1.0E-4
                        ? toPlayer.normalize().scale(-Math.max(1.2, vel.length() * 1.4))
                        : player.getLookAngle().scale(1.5);
                proj.setDeltaMovement(away);
                proj.setOwner(player);
                proj.hurtMarked = true;
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        proj.getX(), proj.getY(), proj.getZ(),
                        6, 0.2, 0.2, 0.2, 0.08);
                level.playSound(null, proj.getX(), proj.getY(), proj.getZ(),
                        SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.7F, 1.35F);
            }
        }
    }

    private static void fireBarrageBlast(ServerPlayer player, ServerLevel level, double yawOffsetDeg, float power) {
        Vec3 start = player.getEyePosition();
        Vec3 dir = rotateYaw(player.getLookAngle(), Math.toRadians(yawOffsetDeg)).normalize();
        double range = 48.0;
        Vec3 end = start.add(dir.scale(range));

        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, start, end,
                new AABB(start, end).inflate(1.2),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                start.distanceToSqr(end));
        Vec3 impact = entity != null ? entity.getEntity().position().add(0, 0.6, 0) : end;

        spawnBeam(level, start.add(dir.scale(0.8)), impact, true);
        level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 3, 0.55, 0.45, 0.55, 0.0);
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 18, 0.85, 0.7, 0.85, 0.1);
        level.sendParticles(ParticleTypes.WITCH, impact.x, impact.y, impact.z, 14, 0.75, 0.65, 0.75, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.75F, 1.2F);
        level.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7F, 1.25F);

        float damage = 24.0F * power;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(impact, impact).inflate(3.5), e -> e != player && e.isAlive())) {
            hurtMagicIgnoreInvuln(level, victim, player, damage);
            victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), 120)); // 6s ignite
            victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 2)); // Wither III
            knockbackFrom(victim, impact, 1.05, 0.4);
        }
    }

    private static Vec3 rotateYaw(Vec3 vec, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(vec.x * cos - vec.z * sin, vec.y, vec.x * sin + vec.z * cos);
    }

    private static void spawnBeam(ServerLevel level, Vec3 from, Vec3 to, boolean barrage) {
        Vec3 diff = to.subtract(from);
        double dist = Math.min(diff.length(), 60.0);
        int steps = Math.max(6, (int) (dist * 1.5));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double x = from.x + diff.x * t;
            double y = from.y + diff.y * t;
            double z = from.z + diff.z * t;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 1, 0.05, 0.05, 0.05, 0.0);
            if (i % 2 == 0) {
                level.sendParticles(barrage ? ParticleTypes.FLAME : ParticleTypes.WITCH,
                        x, y, z, 1, 0.04, 0.04, 0.04, 0.0);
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

    private static final class ShieldState {
        int remainingTicks;

        ShieldState(int remainingTicks) {
            this.remainingTicks = remainingTicks;
        }
    }

    private static final class BarrageState {
        int ticks;
        final float power;

        BarrageState(float power) {
            this.power = power;
        }
    }

    /** R — Arcane Repulsor: huge 60-block green eldritch beam (34 direct + 22 AoE explosion damage, 25t CD). */
    private static class ArcaneRepulsor implements Ability {
        private static final double RANGE = 60.0, EXPLOSION_RADIUS = 4.2;

        public Identifier id() { return DoomsdayHeroes.id("doom_repulsor"); }
        public int cooldownTicks() { return 25; }
        public int energyCost() { return 20; }
        public int instabilityGain() { return 18; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 start = player.getEyePosition();
            HitResult block = player.pick(RANGE, 1.0F, false);
            Vec3 end = block.getType() == HitResult.Type.MISS
                    ? start.add(player.getLookAngle().scale(RANGE)) : block.getLocation();

            EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, start, end,
                    new AABB(start, end).inflate(1.25),
                    e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                    start.distanceToSqr(end));
            Vec3 impact = entity != null ? entity.getEntity().position().add(0, 0.7, 0) : end;

            spawnBeam(level, start.add(player.getLookAngle().scale(0.8)), impact, false);
            level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 4, 0.5, 0.4, 0.5, 0.0);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, impact.x, impact.y, impact.z, 28, 1.1, 0.9, 1.1, 0.16);
            level.sendParticles(ParticleTypes.WITCH, impact.x, impact.y, impact.z, 18, 0.85, 0.75, 0.85, 0.12);
            level.sendParticles(ParticleTypes.SMOKE, impact.x, impact.y, impact.z, 14, 0.65, 0.5, 0.65, 0.08);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.9F, 1.05F);
            level.playSound(null, impact.x, impact.y, impact.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85F, 1.15F);

            LivingEntity direct = entity != null && entity.getEntity() instanceof LivingEntity le ? le : null;
            if (direct != null && direct.isAlive()) {
                hurtMagicIgnoreInvuln(level, direct, player, 34.0F * power);
                knockbackFrom(direct, start, 1.35, 0.48);
            }

            float splash = 22.0F * power;
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(impact, impact).inflate(EXPLOSION_RADIUS), e -> e != player && e != direct && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, splash);
                knockbackFrom(victim, impact, 1.2, 0.48);
            }
            return true;
        }
    }

    /** G — Doombot Shield: 10s barrier granting Absorption V + Resistance III, shock pulses (12 dmg), & projectile deflection. */
    private class DoombotShield implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("doom_shield"); }
        public int cooldownTicks() { return 180; }
        public int energyCost() { return 30; }
        public int instabilityGain() { return 15; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            shields.put(player.getUUID(), new ShieldState(200)); // 10s reactive barrier

            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 4)); // Absorption V
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 2)); // Resistance III

            Vec3 center = player.position();
            spawnGreenRing(level, center.add(0, 0.8, 0), 3.6, 26);
            level.sendParticles(ParticleTypes.WITCH, center.x, center.y + 1.0, center.z, 24, 1.25, 0.85, 1.25, 0.14);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.1F);

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(5.0), e -> e != player && e.isAlive())) {
                hurtMagicIgnoreInvuln(level, victim, player, 12.0F * power);
                knockbackFrom(victim, center, 1.65, 0.55);
            }

            player.displayClientMessage(Component.translatable("message.doomsdayheroes.doom_shield_active"), true);
            return true;
        }
    }

    /** V — Latverian Barrage: 5 rapid staggered energy blasts in a wide arc (24 AoE dmg, Wither III, 6s fire). */
    private class LatverianBarrage implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("doom_barrage"); }
        public int cooldownTicks() { return 130; }
        public int energyCost() { return 35; }
        public int instabilityGain() { return 25; }

        public boolean activate(ServerPlayer player, float power) {
            fireBarrageBlast(player, player.level(), -20.0, power);
            barrages.put(player.getUUID(), new BarrageState(power));
            return true;
        }
    }
}
