package com.example.doomsday.entity;

import com.example.doomsday.mission.MissionManager;
import com.example.doomsday.power.PowerManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Living Neo-Tokyo civilian NPC:
 *  - Exchanges short overhead/proximity chat conversations with nearby civilians
 *  - Flees and shouts panicked dialogue when villains/bosses or missions are nearby
 *  - Turns to face, waves/nods, and greets players contextually based on their active hero kit
 *  - Quest-givers display clean overhead role names and offer mission hints / direct mission starts
 */
public class CityCivilianEntity extends Villager {
    private static final String[] CIVILIAN_NAMES = {
            "Kenji", "Yuki", "Hana", "Ren", "Sora", "Mei", "Takumi", "Aoi", "Haru", "Kaito"
    };

    private static final String[] CHAT_OPENERS = {
            "Did you see that red glow over the shrine?",
            "Ramen at the corner stall is amazing today.",
            "Hope the heroes are keeping an eye on the tower...",
            "The neon signs at Shibuya feel extra bright tonight.",
            "I heard metallic footsteps near the subway last night.",
            "Tokyo Skytree's lights flickered for a second earlier!"
    };

    private static final String[] CHAT_REPLIES = {
            "Yeah, it gave me chills. Better stay indoors tonight.",
            "Right? I'm grabbing a bowl before the rush!",
            "As long as Spider-Man and Iron Man are out there, we're safe.",
            "Honestly I'm just glad the trains are still running.",
            "Do you think Doctor Doom is behind it?",
            "Stay sharp — something huge is building over the plaza."
    };

    private static final String[] PANIC_LINES = {
            "Run! It's Scarlet Witch!",
            "Clear the Shibuya crossing!",
            "Doombots! Everybody take cover!",
            "Somebody call the heroes!",
            "Get to the shelter — now!"
    };

    private static final String[] CHEER_LINES = {
            "You did it! Neo-Tokyo is safe!",
            "Thank you, hero! We owe you everything!",
            "Incredible! Did everyone see that?!",
            "The sky is clearing up! Long live our heroes!"
    };

    private static final String[] CIVILIAN_ROLES = {
            "§bResident", "§6Ramen Chef", "§dStudent", "§aCommuter", "§ePhotographer", "§cShrine Guide"
    };

    private String baseName = "Citizen";
    private String roleTag = "§bResident";
    private boolean questGiver = false;
    private String assignedMissionId = "";
    private int speechRevertTicks = 0;
    private int chatCooldown = 120;
    private int panicCooldown = 0;
    private int pendingReplyDelay = 0;
    private String pendingReplyText = null;
    private int pauseTicks = 0;
    private int giftCooldown = 0;
    private UUID facingTargetId = null;

    public CityCivilianEntity(EntityType<? extends Villager> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.roleTag = CIVILIAN_ROLES[this.random.nextInt(CIVILIAN_ROLES.length)];
        this.baseName = this.roleTag + " §f" + CIVILIAN_NAMES[this.random.nextInt(CIVILIAN_NAMES.length)];
        this.setCustomName(Component.literal(this.baseName));
        this.setCustomNameVisible(true);
        this.chatCooldown = 140 + this.random.nextInt(260);
    }

    public static AttributeSupplier.Builder createCivilianAttributes() {
        return Villager.createAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.52));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 7.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    public void configureAsQuestGiver(String name, String missionId) {
        this.questGiver = true;
        this.assignedMissionId = missionId == null ? "" : missionId;
        this.baseName = "§e[!] §6" + name;
        this.setCustomName(Component.literal(this.baseName));
        this.setCustomNameVisible(true);
        this.setInvulnerable(true);
    }

    public boolean isQuestGiver() {
        return questGiver;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        // Skip vanilla Brain schedule to prevent dimension/POI issues and run crisp custom civilian AI.
        if (this.chatCooldown > 0) this.chatCooldown--;
        if (this.panicCooldown > 0) this.panicCooldown--;
        if (this.giftCooldown > 0) this.giftCooldown--;

        if (this.speechRevertTicks > 0) {
            this.speechRevertTicks--;
            if (this.speechRevertTicks == 0) {
                this.setCustomName(Component.literal(this.baseName));
            }
        }

        if (this.pendingReplyDelay > 0) {
            this.pendingReplyDelay--;
            if (this.pendingReplyDelay == 0 && this.pendingReplyText != null) {
                sayLine(level, this.pendingReplyText, "§b", 85);
                this.pendingReplyText = null;
            }
        }

        if (this.pauseTicks > 0) {
            this.pauseTicks--;
            this.getNavigation().stop();
            if (this.facingTargetId != null) {
                var target = level.getEntity(this.facingTargetId);
                if (target != null) {
                    this.getLookControl().setLookAt(target, 30.0F, 30.0F);
                }
            }
            return;
        }

        // Check for nearby villains/bosses — switch to panic flee mode!
        LivingEntity threat = findNearestThreat(level, 18.0);
        if (threat != null) {
            if (!this.questGiver) {
                Vec3 away = this.position().subtract(threat.position());
                Vec3 flat = new Vec3(away.x, 0, away.z);
                if (flat.lengthSqr() > 1.0E-4) {
                    Vec3 dir = flat.normalize();
                    Vec3 dest = this.position().add(dir.scale(10.0));
                    this.getNavigation().moveTo(dest.x, this.getY(), dest.z, 1.05);
                }
            }
            if (this.panicCooldown <= 0) {
                String line = (threat instanceof ScarletWitchBoss)
                        ? "Run! It's Scarlet Witch!"
                        : (threat instanceof DoctorDoomBoss)
                        ? "It's Doctor Doom! Flee!"
                        : PANIC_LINES[this.random.nextInt(PANIC_LINES.length)];
                sayLine(level, line, "§c", 80);
                this.panicCooldown = 160 + this.random.nextInt(140);
                this.chatCooldown = 200;
            }
            return;
        }

        // Low-reputation reactivity: civilians flee on sight from notorious villains!
        if (!this.questGiver) {
            for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class,
                    this.getBoundingBox().inflate(14.0), ServerPlayer::isAlive)) {
                if (com.example.doomsday.world.WorldEventManager.data(sp).reputation <= -25) {
                    Vec3 away = this.position().subtract(sp.position());
                    Vec3 flat = new Vec3(away.x, 0, away.z);
                    if (flat.lengthSqr() > 1.0E-4) {
                        Vec3 dest = this.position().add(flat.normalize().scale(10.0));
                        this.getNavigation().moveTo(dest.x, this.getY(), dest.z, 1.08);
                    }
                    if (this.panicCooldown <= 0) {
                        sayLine(level, "It's a wanted menace! Run!", "§c", 75);
                        this.panicCooldown = 180 + this.random.nextInt(120);
                    }
                    return;
                }
            }
        }

        // NPC-to-NPC conversation when wandering within ~5 blocks of another civilian
        if (this.chatCooldown <= 0 && !this.questGiver) {
            List<CityCivilianEntity> nearby = level.getEntitiesOfClass(CityCivilianEntity.class,
                    this.getBoundingBox().inflate(5.0),
                    other -> other != this && other.isAlive() && other.pauseTicks <= 0 && other.chatCooldown <= 40);
            if (!nearby.isEmpty()) {
                CityCivilianEntity partner = nearby.get(0);
                int idx = this.random.nextInt(CHAT_OPENERS.length);
                this.pauseWith(partner.getUUID(), 85);
                partner.pauseWith(this.getUUID(), 95);
                this.sayLine(level, CHAT_OPENERS[idx], "§a", 80);
                partner.queueReply(CHAT_REPLIES[idx], 45);
                this.chatCooldown = 300 + this.random.nextInt(260);
                partner.chatCooldown = 300 + this.random.nextInt(260);
            } else {
                this.chatCooldown = 80;
            }
        }
    }

    public void cheer(ServerLevel level) {
        String line = CHEER_LINES[this.random.nextInt(CHEER_LINES.length)];
        sayLine(level, line, "§a", 95);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                this.getX(), this.getY() + 1.4, this.getZ(), 10, 0.4, 0.4, 0.4, 0.08);
    }

    private void pauseWith(UUID targetId, int ticks) {
        this.facingTargetId = targetId;
        this.pauseTicks = ticks;
        this.getNavigation().stop();
    }

    private void queueReply(String line, int delayTicks) {
        this.pendingReplyText = line;
        this.pendingReplyDelay = delayTicks;
    }

    private LivingEntity findNearestThreat(ServerLevel level, double radius) {
        List<LivingEntity> threats = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(this.position(), this.position()).inflate(radius),
                e -> e.isAlive() && (e instanceof ScarletWitchBoss
                        || e instanceof DoctorDoomBoss
                        || e instanceof DoombotEntity
                        || e instanceof DroneStrikerEntity
                        || e instanceof Monster));
        LivingEntity closest = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : threats) {
            double d = e.distanceToSqr(this);
            if (d < bestDist) {
                bestDist = d;
                closest = e;
            }
        }
        return closest;
    }

    private void sayLine(ServerLevel level, String line, String color, int bubbleTicks) {
        // Floating overhead speech bubble via temporary custom name
        String cleanLabel = stripCodes(this.baseName);
        this.setCustomName(Component.literal(color + "\"" + line + "\""));
        this.setCustomNameVisible(true);
        this.speechRevertTicks = bubbleTicks;

        // Clean proximity chat to nearby players
        Component chat = Component.literal(color + "[" + cleanLabel + "]§r " + line);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class,
                this.getBoundingBox().inflate(18.0))) {
            player.sendSystemMessage(chat);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player.level() instanceof ServerLevel level && player instanceof ServerPlayer sp) {
            this.pauseWith(sp.getUUID(), 65);
            this.swing(InteractionHand.MAIN_HAND);
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.7F, 1.05F);

            if (this.questGiver && !this.assignedMissionId.isEmpty() && !MissionManager.hasActiveMission(sp)) {
                sayLine(level, "We need a hero! Deploying mission briefing — press M anytime!", "§e", 95);
                MissionManager.startMission(sp, this.assignedMissionId);
                return InteractionResult.SUCCESS;
            }

            Identifier kit = PowerManager.data(sp).active;
            String heroPath = kit != null ? kit.getPath() : "";
            int rep = com.example.doomsday.world.WorldEventManager.data(sp).reputation;
            String greeting;
            String color;
            if (rep <= -25) {
                greeting = "Stay away from me! Someone call the Enforcers!";
                color = "§c";
            } else if (rep >= 40 && !isVillainKit(heroPath)) {
                greeting = getHeroGreeting(heroPath) + " You're a true legend!";
                color = "§a";
                if (this.giftCooldown <= 0 && this.random.nextInt(3) == 0) {
                    this.giftCooldown = 2400;
                    net.minecraft.world.item.ItemStack gift = rep >= 120
                            ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE, 1)
                            : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF, 2);
                    if (!sp.getInventory().add(gift)) sp.drop(gift, false);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 1.4, this.getZ(), 8, 0.35, 0.35, 0.35, 0.05);
                    sp.displayClientMessage(Component.literal("§aA grateful citizen tossed you supplies!"), true);
                }
            } else {
                greeting = getHeroGreeting(heroPath);
                color = isVillainKit(heroPath) ? "§c" : "§b";
                if (!isVillainKit(heroPath) && this.giftCooldown <= 0 && this.random.nextInt(4) == 0) {
                    this.giftCooldown = 1200;
                    com.example.doomsday.world.WorldEventManager.addReputation(sp, 2, "Friendly greeting");
                }
            }
            sayLine(level, greeting, color, 95);

            // Occasional mission hint from non-quest civilians
            if (!isVillainKit(heroPath) && !MissionManager.hasActiveMission(sp) && this.random.nextInt(2) == 0) {
                sp.displayClientMessage(Component.literal("§7Hint: Press §eM§7 or type §e/doom mission§7 to view Story Missions!"), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private boolean isVillainKit(String heroPath) {
        return "doom".equals(heroPath) || "scarlet_witch".equals(heroPath);
    }

    private String getHeroGreeting(String heroPath) {
        return switch (heroPath) {
            case "spider_man" -> "Whoa, Spider-Man! Thanks for protecting the streets!";
            case "iron_man" -> "Mr. Stark! Can I get a photo by the Neon Plaza?!";
            case "thor" -> "By the Bifrost — it's Thor! Please protect the shrine!";
            case "captain_america" -> "Captain America! Seeing that shield gives us all hope.";
            case "human_torch" -> "Whoa! Watch the neon banners, Human Torch — huge fan!";
            case "invisible_woman" -> "Invisible Woman! Thank you for keeping our families safe.";
            case "mr_fantastic" -> "Mr. Fantastic! Do you know what's causing the red energy?";
            case "the_thing" -> "It's clobberin' time! Show those Doombots what you've got!";
            case "doom" -> "P-please spare us, Doctor Doom! We mean no trouble!";
            case "scarlet_witch" -> "Stay back! That crimson magic... it's tearing the sky!";
            default -> "Strange energy is surging near Kyoto Shrine — press M for missions!";
        };
    }

    private static String stripCodes(String s) {
        return s.replaceAll("§.", "");
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }
}
