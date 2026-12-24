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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class InvisibleWomanKit implements HeroKit {
    public static final Identifier ID = DoomsdayHeroes.id("invisible_woman");

    private static final Identifier FALL_MULT_ID = DoomsdayHeroes.id("psionic_fall_reduction");

    private final Map<UUID, Integer> domeTicks = new HashMap<>();

    private final Ability primary = new PsionicWave();
    private final Ability secondary = new Vanish();
    private final Ability tertiary = new ForceDome();
    private final Ability quaternary = new GravityCrush();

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
        AttributeInstance fallMult = player.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER);
        if (fallMult != null && !fallMult.hasModifier(FALL_MULT_ID)) {
            fallMult.addTransientModifier(new AttributeModifier(FALL_MULT_ID, -0.5, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onRemove(ServerPlayer player) {
        AttributeInstance fallMult = player.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER);
        if (fallMult != null) fallMult.removeModifier(FALL_MULT_ID);
        domeTicks.remove(player.getUUID());
    }

    @Override
    public void tick(ServerPlayer player) {
        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 0, true, false, true));
        }

        UUID uuid = player.getUUID();
        Integer dome = domeTicks.get(uuid);
        if (dome != null) {
            ServerLevel level = player.level();
            Vec3 center = player.position();
            if (dome % 4 == 0) {
                spawnPsionicRing(level, center.add(0, 1.0, 0), 3.6, 18);
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(center, center).inflate(5.5), e -> e != player && e.isAlive())) {
                    knockbackFrom(victim, center, 1.55, 0.42);
                }
            }
            // Deflect projectiles away from the dome
            for (Projectile proj : level.getEntitiesOfClass(Projectile.class,
                    new AABB(center.add(0, 1.0, 0), center.add(0, 1.0, 0)).inflate(4.0),
                    p -> p.isAlive() && p.getOwner() != player)) {
                Vec3 away = proj.position().subtract(center.add(0, 1.0, 0));
                if (away.lengthSqr() > 1.0E-4) {
                    proj.setDeltaMovement(away.normalize().scale(1.6));
                    proj.setOwner(player);
                    proj.hurtMarked = true;
                }
            }
            if (dome <= 1) domeTicks.remove(uuid);
            else domeTicks.put(uuid, dome - 1);
        }
    }

    private static void spawnPsionicRing(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0 * i) / points;
            level.sendParticles(ParticleTypes.END_ROD,
                    center.x + Math.cos(angle) * radius, center.y, center.z + Math.sin(angle) * radius,
                    1, 0.04, 0.06, 0.04, 0.0);
        }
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

    /** R — Psionic Wave: invisible high-force directional shockwave blasting mobs back (32 dmg). */
    private static class PsionicWave implements Ability {
        private static final double RANGE = 14.0;

        public Identifier id() { return DoomsdayHeroes.id("psionic_wave"); }
        public int cooldownTicks() { return 30; }
        public int energyCost() { return 18; }
        public int instabilityGain() { return 14; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 origin = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();

            for (double d = 1.5; d <= RANGE; d += 1.5) {
                Vec3 p = origin.add(look.scale(d));
                level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 3, 0.7, 0.7, 0.7, 0.04);
                level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, 0.6, 0.5, 0.6, 0.02);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9F, 1.5F);

            float damage = 32.0F * power;
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(origin, origin.add(look.scale(RANGE))).inflate(3.0), e -> e != player && e.isAlive())) {
                Vec3 toV = victim.getBoundingBox().getCenter().subtract(origin);
                double proj = toV.dot(look);
                if (proj < 0 || proj > RANGE) continue;
                hurtMagicIgnoreInvuln(level, victim, player, damage);
                victim.setDeltaMovement(look.x * 2.1, Math.max(victim.getDeltaMovement().y, 0.6), look.z * 2.1);
                victim.hurtMarked = true;
                if (victim instanceof ServerPlayer sp) {
                    sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                }
            }
            return true;
        }
    }

    /** G — Vanish: true Invisibility + Speed II for 10s & clears nearby mob aggro. */
    private static class Vanish implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("psionic_vanish"); }
        public int cooldownTicks() { return 160; }
        public int energyCost() { return 25; }
        public int instabilityGain() { return 14; }

        public boolean activate(ServerPlayer player, float power) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, false, false, true));

            ServerLevel level = player.level();
            for (Mob mob : level.getEntitiesOfClass(Mob.class,
                    player.getBoundingBox().inflate(24.0), m -> m.getTarget() == player)) {
                mob.setTarget(null);
            }
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.5, 0.8, 0.5, 0.08);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6F, 1.8F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.vanish_active"), true);
            return true;
        }
    }

    /** V — Force Dome: 8s barrier granting Absorption VI + continuously pushes mobs outward. */
    private class ForceDome implements Ability {
        public Identifier id() { return DoomsdayHeroes.id("psionic_dome"); }
        public int cooldownTicks() { return 170; }
        public int energyCost() { return 30; }
        public int instabilityGain() { return 18; }

        public boolean activate(ServerPlayer player, float power) {
            domeTicks.put(player.getUUID(), 160);
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 5)); // Absorption VI
            spawnPsionicRing(player.level(), player.position().add(0, 1.0, 0), 4.0, 26);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.35F);
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.force_dome_active"), true);
            return true;
        }
    }

    /** C — Gravity Crush: implodes a 10-block area ahead, pulling enemies in & slamming for 75 magic dmg. */
    private static class GravityCrush implements Ability {
        private static final double RANGE = 24.0, RADIUS = 10.0;

        public Identifier id() { return DoomsdayHeroes.id("psionic_crush"); }
        public int cooldownTicks() { return 160; }
        public int energyCost() { return 40; }
        public int instabilityGain() { return 28; }

        public boolean activate(ServerPlayer player, float power) {
            ServerLevel level = player.level();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            BlockHitResult hit = level.clip(new ClipContext(
                    eye, eye.add(look.scale(RANGE)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            Vec3 center = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : eye.add(look.scale(12.0));

            spawnPsionicRing(level, center.add(0, 0.8, 0), RADIUS * 0.5, 24);
            spawnPsionicRing(level, center.add(0, 1.2, 0), RADIUS, 36);
            level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.8, center.z, 8, 2.5, 1.0, 2.5, 0.0);
            level.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 1.0, center.z, 60, 4.0, 2.0, 4.0, 0.25);
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.7F);

            float damage = 75.0F * power; // 75 base, 112.5 at 60+ instability
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(RADIUS), e -> e != player && e.isAlive())) {
                Vec3 pull = center.subtract(victim.position());
                double dist = pull.length();
                if (dist > 0.5) {
                    victim.setDeltaMovement(pull.normalize().scale(Math.min(2.0, dist * 0.28)).add(0, 0.45, 0));
                    victim.hurtMarked = true;
                    if (victim instanceof ServerPlayer sp) {
                        sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                    }
                }
                hurtMagicIgnoreInvuln(level, victim, player, damage);
            }
            player.displayClientMessage(Component.translatable("message.doomsdayheroes.gravity_crush_active"), true);
            return true;
        }
    }
}
