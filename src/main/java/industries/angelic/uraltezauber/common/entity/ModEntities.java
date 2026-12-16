package industries.angelic.uraltezauber.common.entity;

import cpw.mods.fml.common.registry.EntityRegistry;
import industries.angelic.uraltezauber.UralteZauber;

public final class ModEntities {

    private static final int PROJECTILE_UPDATE_FREQUENCY = 10;

    private static final int MAGIC_MISSILE_ID = 0;
    private static final int ZOMBIE_MINION_ID = 1;
    private static final int SMOKE_BOMB_ID = 2;
    private static final int SPELL_SNOWBALL_ID = 3;
    private static final int THUNDERBOLT_ID = 4;
    private static final int DART_ID = 5;
    private static final int MAGIC_FIREBALL_ID = 6;
    private static final int LARGE_MAGIC_FIREBALL_ID = 7;
    private static final int FIREBOMB_ID = 8;
    private static final int FIRE_SIGIL_ID = 9;
    private static final int FIREBOLT_ID = 10;
    private static final int POCKET_FURNACE_ID = 11;
    private static final int SNOW_GOLEM_MINION_ID = 12;
    private static final int ICE_SHARD_ID = 13;
    private static final int FROST_SIGIL_ID = 14;
    private static final int SPARK_BOMB_ID = 15;
    private static final int HOMING_SPARK_ID = 16;
    private static final int LIGHTNING_SIGIL_ID = 17;
    private static final int LIGHTNING_ARROW_ID = 18;
    private static final int SKELETON_MINION_ID = 19;
    private static final int SKELETON_MINION_ARROW_ID = 20;
    private static final int BUBBLE_ID = 21;
    private static final int POISON_BOMB_ID = 22;
    private static final int SPIRIT_WOLF_ID = 23;
    private static final int CONJURED_ARROW_ID = 24;
    private static final int FORCE_ARROW_ID = 25;
    private static final int POCKET_WORKBENCH_ID = 26;
    private static final int SHIELD_ID = 27;
    private static final int BLAZE_MINION_ID = 28;
    private static final int BLAZE_MINION_FIREBALL_ID = 29;
    private static final int RING_OF_FIRE_ID = 30;
    private static final int BLIZZARD_ID = 31;
    private static final int ICE_WRAITH_ID = 32;
    private static final int ICE_CHARGE_ID = 33;
    private static final int ICE_LANCE_ID = 34;
    private static final int ICE_SPIKE_ID = 35;
    private static final int LIGHTNING_WRAITH_ID = 36;
    private static final int LIGHTNING_DISC_ID = 37;
    private static final int SPELL_WITHER_SKULL_ID = 38;
    private static final int DARKNESS_ORB_ID = 39;
    private static final int DECAY_ID = 40;
    private static final int TORNADO_ID = 41;
    private static final int SPIRIT_HORSE_ID = 42;
    private static final int SPIDER_MINION_ID = 43;
    private static final int MAGIC_SLIME_ID = 44;
    private static final int FORCE_ORB_ID = 45;

    public static void register() {
        EntityRegistry.registerModEntity(EntityWizard.class, "wizard", 82, UralteZauber.MODID, 80, 3, true);
        EntityRegistry.registerModEntity(EntityEvilWizard.class, "evil_wizard", 83, UralteZauber.MODID, 80, 3, true);
        EntityRegistry.registerModEntity(EntityJournalCrow.class, "journal_crow", 81, UralteZauber.MODID, 64, 2, true);
        EntityRegistry.registerModEntity(EntityTimeBubble.class, "time_bubble", 80, UralteZauber.MODID, 192, 20, false);
        EntityRegistry
            .registerModEntity(EntityPossessionArrow.class, "possession_arrow", 78, UralteZauber.MODID, 128, 5, true);
        EntityRegistry
            .registerModEntity(EntityPossessionPotion.class, "possession_potion", 79, UralteZauber.MODID, 128, 5, true);
        EntityRegistry.registerModEntity(EntityStormcloud.class, "stormcloud", 67, UralteZauber.MODID, 128, 3, true);
        EntityRegistry.registerModEntity(
            EntityLevitatingSpellBlock.class,
            "levitating_block",
            73,
            UralteZauber.MODID,
            128,
            1,
            true);
        EntityRegistry.registerModEntity(
            EntityDragonBreathCloud.class,
            "dragon_breath_cloud",
            70,
            UralteZauber.MODID,
            128,
            20,
            false);
        EntityRegistry.registerModEntity(
            EntityDragonSpellFireball.class,
            "dragon_fireball",
            71,
            UralteZauber.MODID,
            128,
            1,
            true);
        EntityRegistry.registerModEntity(EntityVexMinion.class, "vex_minion", 74, UralteZauber.MODID, 96, 2, true);
        EntityRegistry
            .registerModEntity(EntityZombiePortal.class, "zombie_portal", 76, UralteZauber.MODID, 128, 20, false);
        EntityRegistry.registerModEntity(EntitySpellBoulder.class, "boulder", 77, UralteZauber.MODID, 128, 3, true);
        EntityRegistry.registerModEntity(
            EntityFlamecatcherArrow.class,
            "flamecatcher_arrow",
            75,
            UralteZauber.MODID,
            128,
            1,
            true);
        EntityRegistry.registerModEntity(EntitySpellFangs.class, "fangs", 72, UralteZauber.MODID, 128, 20, false);
        EntityRegistry.registerModEntity(EntitySpellTotem.class, "spell_totem", 69, UralteZauber.MODID, 128, 20, false);
        EntityRegistry
            .registerModEntity(EntitySpellShulkerBullet.class, "shulker_bullet", 68, UralteZauber.MODID, 128, 1, true);
        EntityRegistry.registerModEntity(EntityEmber.class, "ember", 65, UralteZauber.MODID, 96, 10, true);
        EntityRegistry
            .registerModEntity(EntityCombustionRune.class, "combustion_rune", 66, UralteZauber.MODID, 96, 10, false);
        EntityRegistry.registerModEntity(EntityIceBarrier.class, "ice_barrier", 63, UralteZauber.MODID, 128, 10, false);
        EntityRegistry
            .registerModEntity(EntityGrappleTether.class, "grapple_tether", 64, UralteZauber.MODID, 128, 10, false);
        EntityRegistry.registerModEntity(EntityIceball.class, "iceball", 62, UralteZauber.MODID, 80, 3, true);
        EntityRegistry
            .registerModEntity(EntityStormElemental.class, "storm_elemental", 53, UralteZauber.MODID, 80, 3, true);
        EntityRegistry
            .registerModEntity(EntityShadowWraith.class, "shadow_wraith", 54, UralteZauber.MODID, 80, 3, true);
        EntityRegistry
            .registerModEntity(EntitySilverfishMinion.class, "silverfish_minion", 55, UralteZauber.MODID, 80, 3, true);
        EntityRegistry
            .registerModEntity(EntitySpectralGolem.class, "spectral_golem", 56, UralteZauber.MODID, 80, 3, true);
        EntityRegistry
            .registerModEntity(EntityLightningHammer.class, "lightning_hammer", 57, UralteZauber.MODID, 160, 3, true);
        EntityRegistry.registerModEntity(EntityEarthquake.class, "earthquake", 58, UralteZauber.MODID, 160, 10, false);
        EntityRegistry.registerModEntity(EntityBlackHole.class, "black_hole", 59, UralteZauber.MODID, 160, 10, false);
        EntityRegistry.registerModEntity(EntityArrowRain.class, "arrow_rain", 60, UralteZauber.MODID, 160, 10, false);
        EntityRegistry.registerModEntity(EntityRainArrow.class, "rain_arrow", 61, UralteZauber.MODID, 128, 10, true);
        EntityRegistry
            .registerModEntity(EntityHealingAura.class, "healing_aura", 46, UralteZauber.MODID, 160, 10, false);
        EntityRegistry.registerModEntity(EntityForcefield.class, "forcefield", 47, UralteZauber.MODID, 160, 10, false);
        EntityRegistry.registerModEntity(EntityHailstorm.class, "hailstorm", 48, UralteZauber.MODID, 160, 10, false);
        EntityRegistry.registerModEntity(EntityMeteor.class, "meteor", 49, UralteZauber.MODID, 160, 3, true);
        EntityRegistry.registerModEntity(EntityDecoy.class, "decoy", 50, UralteZauber.MODID, 80, 3, true);
        EntityRegistry.registerModEntity(EntityPhoenix.class, "phoenix", 51, UralteZauber.MODID, 80, 3, true);
        EntityRegistry.registerModEntity(EntityIceGiant.class, "ice_giant", 52, UralteZauber.MODID, 80, 3, true);
        EntityRegistry.registerModEntity(
            EntityMagicMissile.class,
            "magic_missile",
            MAGIC_MISSILE_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityZombieMinion.class,
            "zombie_minion",
            ZOMBIE_MINION_ID,
            UralteZauber.MODID,
            80,
            3,
            false);
        EntityRegistry.registerModEntity(
            EntitySmokeBomb.class,
            "smoke_bomb",
            SMOKE_BOMB_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntitySpellSnowball.class,
            "spell_snowball",
            SPELL_SNOWBALL_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityThunderbolt.class,
            "thunderbolt",
            THUNDERBOLT_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityDart.class,
            "dart",
            DART_ID,
            UralteZauber.MODID,
            128,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityMagicFireball.class,
            "magic_fireball",
            MAGIC_FIREBALL_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityLargeMagicFireball.class,
            "large_magic_fireball",
            LARGE_MAGIC_FIREBALL_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityFirebomb.class,
            "firebomb",
            FIREBOMB_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry
            .registerModEntity(EntityFireSigil.class, "fire_sigil", FIRE_SIGIL_ID, UralteZauber.MODID, 160, 10, false);
        EntityRegistry.registerModEntity(
            EntityFirebolt.class,
            "firebolt",
            FIREBOLT_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityPocketFurnace.class,
            "pocket_furnace",
            POCKET_FURNACE_ID,
            UralteZauber.MODID,
            160,
            10,
            false);
        EntityRegistry.registerModEntity(
            EntitySnowGolemMinion.class,
            "snow_golem_minion",
            SNOW_GOLEM_MINION_ID,
            UralteZauber.MODID,
            80,
            3,
            false);
        EntityRegistry.registerModEntity(
            EntityIceShard.class,
            "ice_shard",
            ICE_SHARD_ID,
            UralteZauber.MODID,
            128,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityFrostSigil.class,
            "frost_sigil",
            FROST_SIGIL_ID,
            UralteZauber.MODID,
            160,
            10,
            false);
        EntityRegistry.registerModEntity(
            EntitySparkBomb.class,
            "spark_bomb",
            SPARK_BOMB_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityHomingSpark.class,
            "spark",
            HOMING_SPARK_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityLightningSigil.class,
            "lightning_sigil",
            LIGHTNING_SIGIL_ID,
            UralteZauber.MODID,
            160,
            10,
            false);
        EntityRegistry.registerModEntity(
            EntityLightningArrow.class,
            "lightning_arrow",
            LIGHTNING_ARROW_ID,
            UralteZauber.MODID,
            128,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntitySkeletonMinion.class,
            "skeleton_minion",
            SKELETON_MINION_ID,
            UralteZauber.MODID,
            80,
            3,
            false);
        EntityRegistry.registerModEntity(
            EntitySkeletonMinionArrow.class,
            "skeleton_minion_arrow",
            SKELETON_MINION_ARROW_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(EntityBubble.class, "bubble", BUBBLE_ID, UralteZauber.MODID, 160, 3, false);
        EntityRegistry.registerModEntity(
            EntityPoisonBomb.class,
            "poison_bomb",
            POISON_BOMB_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry
            .registerModEntity(EntitySpiritWolf.class, "spirit_wolf", SPIRIT_WOLF_ID, UralteZauber.MODID, 80, 3, false);
        EntityRegistry.registerModEntity(
            EntityConjuredArrow.class,
            "conjured_arrow",
            CONJURED_ARROW_ID,
            UralteZauber.MODID,
            128,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityForceArrow.class,
            "force_arrow",
            FORCE_ARROW_ID,
            UralteZauber.MODID,
            128,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityPocketWorkbench.class,
            "pocket_workbench",
            POCKET_WORKBENCH_ID,
            UralteZauber.MODID,
            160,
            3,
            false);
        EntityRegistry.registerModEntity(EntityShield.class, "shield", SHIELD_ID, UralteZauber.MODID, 160, 2, true);
        EntityRegistry.registerModEntity(
            EntityBlazeMinion.class,
            "blaze_minion",
            BLAZE_MINION_ID,
            UralteZauber.MODID,
            80,
            3,
            false);
        EntityRegistry.registerModEntity(
            EntityBlazeMinionFireball.class,
            "blaze_minion_fireball",
            BLAZE_MINION_FIREBALL_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityRingOfFire.class,
            "ring_of_fire",
            RING_OF_FIRE_ID,
            UralteZauber.MODID,
            160,
            3,
            false);
        EntityRegistry
            .registerModEntity(EntityBlizzard.class, "blizzard", BLIZZARD_ID, UralteZauber.MODID, 160, 3, false);
        EntityRegistry
            .registerModEntity(EntityIceWraith.class, "ice_wraith", ICE_WRAITH_ID, UralteZauber.MODID, 80, 3, false);
        EntityRegistry.registerModEntity(
            EntityLightningWraith.class,
            "lightning_wraith",
            LIGHTNING_WRAITH_ID,
            UralteZauber.MODID,
            80,
            3,
            false);
        EntityRegistry.registerModEntity(
            EntityIceCharge.class,
            "ice_charge",
            ICE_CHARGE_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityIceLance.class,
            "ice_lance",
            ICE_LANCE_ID,
            UralteZauber.MODID,
            128,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry
            .registerModEntity(EntityIceSpike.class, "ice_spike", ICE_SPIKE_ID, UralteZauber.MODID, 160, 3, false);
        EntityRegistry.registerModEntity(
            EntityLightningDisc.class,
            "lightning_disc",
            LIGHTNING_DISC_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntitySpellWitherSkull.class,
            "spell_wither_skull",
            SPELL_WITHER_SKULL_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(
            EntityDarknessOrb.class,
            "darkness_orb",
            DARKNESS_ORB_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
        EntityRegistry.registerModEntity(EntityDecay.class, "decay", DECAY_ID, UralteZauber.MODID, 160, 3, false);
        EntityRegistry.registerModEntity(EntityTornado.class, "tornado", TORNADO_ID, UralteZauber.MODID, 160, 3, false);
        EntityRegistry.registerModEntity(
            EntitySpiritHorse.class,
            "spirit_horse",
            SPIRIT_HORSE_ID,
            UralteZauber.MODID,
            80,
            3,
            false);
        EntityRegistry.registerModEntity(
            EntitySpiderMinion.class,
            "spider_minion",
            SPIDER_MINION_ID,
            UralteZauber.MODID,
            80,
            3,
            false);
        EntityRegistry
            .registerModEntity(EntityMagicSlime.class, "magic_slime", MAGIC_SLIME_ID, UralteZauber.MODID, 80, 3, false);
        EntityRegistry.registerModEntity(
            EntityForceOrb.class,
            "force_orb",
            FORCE_ORB_ID,
            UralteZauber.MODID,
            64,
            PROJECTILE_UPDATE_FREQUENCY,
            true);
    }

    private ModEntities() {}
}
