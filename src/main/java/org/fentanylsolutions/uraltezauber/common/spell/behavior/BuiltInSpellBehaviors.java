package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.potion.Potion;

import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.entity.EntityShadowWraith;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySilverfishMinion;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpectralGolem;
import org.fentanylsolutions.uraltezauber.common.entity.EntityStormElemental;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class BuiltInSpellBehaviors {

    public static void register() {
        UralteZauberAPI.registerSpellBehavior(SpellIds.FIRESTORM, new FirestormBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FLAMECATCHER, new FlamecatcherBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ZOMBIE_APOCALYPSE, new ZombieApocalypseBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FOREST_OF_THORNS, new ForestOfThornsBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.BOULDER, new BoulderBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CELESTIAL_SMITE, new CelestialSmiteBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SPEED_TIME, new SpeedTimeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SLOW_TIME, new SlowTimeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.RESURRECTION, new ResurrectionBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.POSSESSION, new PossessionBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.MIRAGE,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.mirage,
                    BuiltInSpellProperties.MIRAGE_DURATION,
                    BuiltInSpellProperties.MIRAGE_STRENGTH)));
        UralteZauberAPI.registerSpellBehavior(SpellIds.GUARDIAN_BEAM, new AdvancedBeamBehavior(true));
        UralteZauberAPI.registerSpellBehavior(SpellIds.RAY_OF_PURIFICATION, new AdvancedBeamBehavior(false));
        UralteZauberAPI.registerSpellBehavior(SpellIds.ARCANE_LOCK, new ArcaneLockBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CONTAINMENT, new ContainmentBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.VEX_SWARM,
            new SummonMasterCreatureBehavior(
                org.fentanylsolutions.uraltezauber.common.entity.EntityVexMinion::new,
                true));
        UralteZauberAPI.registerSpellBehavior(SpellIds.SATIETY, new SatietyBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.GREATER_WARD,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.ward,
                    BuiltInSpellProperties.WARD_DURATION,
                    BuiltInSpellProperties.WARD_STRENGTH)));
        UralteZauberAPI.registerSpellBehavior(SpellIds.GREATER_TELEKINESIS, new GreaterTelekinesisBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.DRAGON_FIREBALL, new DragonFireballBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FANGS, new FangsBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.WITHERING_TOTEM, new TotemBehavior(false));
        UralteZauberAPI.registerSpellBehavior(SpellIds.RADIANT_TOTEM, new TotemBehavior(true));
        UralteZauberAPI.registerSpellBehavior(SpellIds.CURSE_OF_UNDEATH, new PermanentCurseBehavior(true));
        UralteZauberAPI.registerSpellBehavior(SpellIds.CURSE_OF_ENFEEBLEMENT, new PermanentCurseBehavior(false));
        UralteZauberAPI.registerSpellBehavior(SpellIds.REMOVE_CURSE, new RemoveCurseBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SHULKER_BULLET, new ShulkerBulletBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.STORMCLOUD,
            new MasterConstructBehavior(MasterConstructBehavior.Kind.STORMCLOUD));
        UralteZauberAPI.registerSpellBehavior(SpellIds.PARALYSIS, new ParalysisBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.FROST_STEP,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.frostStep,
                    BuiltInSpellProperties.FROST_STEP_DURATION,
                    BuiltInSpellProperties.FROST_STEP_STRENGTH)));
        UralteZauberAPI.registerSpellBehavior(SpellIds.PERMAFROST, new PermafrostBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.DISINTEGRATION, new DisintegrationBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.COMBUSTION_RUNE, new CombustionRuneBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.GRAPPLE, new GrappleBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FROST_BARRIER, new FrostBarrierBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CHARGE, new ChargeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.MINE, new MineBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CONJURE_BLOCK, new ConjureBlockBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.MUFFLE,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.muffle,
                    BuiltInSpellProperties.MUFFLE_DURATION,
                    BuiltInSpellProperties.MUFFLE_STRENGTH)));
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.WARD,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.ward,
                    BuiltInSpellProperties.WARD_DURATION,
                    BuiltInSpellProperties.WARD_STRENGTH)));
        UralteZauberAPI.registerSpellBehavior(SpellIds.EVADE, new EvadeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ICEBALL, new IceballBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.BLINDING_FLASH,
            new UtilityAreaBehavior(UtilityAreaBehavior.Kind.BLINDING_FLASH));
        UralteZauberAPI.registerSpellBehavior(SpellIds.REVERSAL, new UtilityRayBehavior(true));
        UralteZauberAPI
            .registerSpellBehavior(SpellIds.ENRAGE, new UtilityAreaBehavior(UtilityAreaBehavior.Kind.ENRAGE));
        UralteZauberAPI.registerSpellBehavior(SpellIds.DIVINATION, new DivinationBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.EMPOWERING_PRESENCE,
            new UtilityAreaBehavior(UtilityAreaBehavior.Kind.EMPOWERING_PRESENCE));
        UralteZauberAPI.registerSpellBehavior(SpellIds.MARK_SACRIFICE, new UtilityRayBehavior(false));
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.LIGHTNING_HAMMER,
            new MasterConstructBehavior(MasterConstructBehavior.Kind.HAMMER));
        UralteZauberAPI.registerSpellBehavior(SpellIds.LIGHTNING_WEB, new LightningWebBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.SUMMON_STORM_ELEMENTAL,
            new SummonMasterCreatureBehavior(EntityStormElemental::new, false));
        UralteZauberAPI
            .registerSpellBehavior(SpellIds.PLAGUE_OF_DARKNESS, new MasterAreaBehavior(MasterAreaBehavior.Kind.PLAGUE));
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_SKELETON_LEGION, new SummonSkeletonBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.SUMMON_SHADOW_WRAITH,
            new SummonMasterCreatureBehavior(EntityShadowWraith::new, false));
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.FORESTS_CURSE,
            new MasterAreaBehavior(MasterAreaBehavior.Kind.FORESTS_CURSE));
        UralteZauberAPI.registerSpellBehavior(SpellIds.FLIGHT, new FlightBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.SILVERFISH_SWARM,
            new SummonMasterCreatureBehavior(EntitySilverfishMinion::new, false));
        UralteZauberAPI.registerSpellBehavior(SpellIds.EARTHQUAKE, new EarthquakeBehavior());
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.BLACK_HOLE,
            new MasterConstructBehavior(MasterConstructBehavior.Kind.BLACK_HOLE));
        UralteZauberAPI
            .registerSpellBehavior(SpellIds.SHOCKWAVE, new MasterAreaBehavior(MasterAreaBehavior.Kind.SHOCKWAVE));
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.SUMMON_IRON_GOLEM,
            new SummonMasterCreatureBehavior(EntitySpectralGolem::new, false));
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.ARROW_RAIN,
            new MasterConstructBehavior(MasterConstructBehavior.Kind.ARROW_RAIN));
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.DIAMONDFLESH,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.diamondflesh,
                    BuiltInSpellProperties.DIAMONDFLESH_DURATION,
                    BuiltInSpellProperties.DIAMONDFLESH_STRENGTH)));
        UralteZauberAPI.registerSpellBehavior(
            SpellIds.FONT_OF_VITALITY,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> Potion.field_76444_x,
                    BuiltInSpellProperties.ABSORPTION_DURATION,
                    BuiltInSpellProperties.ABSORPTION_STRENGTH),
                new ConfiguredBuffBehavior.Effect(
                    () -> Potion.regeneration,
                    BuiltInSpellProperties.REGENERATION_DURATION,
                    BuiltInSpellProperties.REGENERATION_STRENGTH)));
        UralteZauberAPI
            .registerSpellBehavior(SpellIds.FONT_OF_MANA, new MasterAreaBehavior(MasterAreaBehavior.Kind.FONT_OF_MANA));
        UralteZauberAPI.registerSpellBehavior(SpellIds.MAGIC_MISSILE, new MagicMissileBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.IGNITE, new IgniteBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SMOKE_BOMB, new SmokeBombBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FREEZE, new FreezeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SNOWBALL, new SnowballBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ARC, new ArcBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.THUNDERBOLT, new ThunderboltBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_ZOMBIE, new SummonZombieBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.MIND_TRICK, new MindTrickBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SNARE, new SnareBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.DART, new DartBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LEAP, new LeapBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LIGHT, new LightBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.HEAL, new HealBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.TELEKINESIS, new TelekinesisBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FLAME_RAY, new FlameRayBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CURE_EFFECTS, new CureEffectsBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.TRANSPORTATION, new TransportationBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FIREBALL, new FireballBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FIREBOMB, new FirebombBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FIRE_SIGIL, new FireSigilBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FIREBOLT, new FireboltBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.POCKET_FURNACE, new PocketFurnaceBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FROST_RAY, new FrostRayBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_SNOW_GOLEM, new SummonSnowGolemBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ICE_SHARD, new IceShardBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ICE_STATUE, new IceStatueBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FROST_SIGIL, new FrostSigilBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LIGHTNING_RAY, new LightningRayBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SPARK_BOMB, new SparkBombBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.HOMING_SPARK, new HomingSparkBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LIGHTNING_SIGIL, new LightningSigilBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LIGHTNING_ARROW, new LightningArrowBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LIFE_DRAIN, new LifeDrainBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_SKELETON, new SummonSkeletonBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.METAMORPHOSIS, new MetamorphosisBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.WITHER, new WitherBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.INTIMIDATE, new IntimidateBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.BANISH, new BanishBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.POISON, new PoisonBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.GROWTH_AURA, new GrowthAuraBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.BUBBLE, new BubbleBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.WHIRLWIND, new WhirlwindBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.POISON_BOMB, new PoisonBombBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_SPIRIT_WOLF, new SummonSpiritWolfBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SIXTH_SENSE, new SixthSenseBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.DARKVISION, new DarkvisionBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.BLINK, new BlinkBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.AGILITY, new AgilityBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CONJURE_SWORD, new ConjureSwordBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CONJURE_PICKAXE, new ConjurePickaxeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CONJURE_BOW, new ConjureBowBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FORCE_ARROW, new ForceArrowBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CLAIRVOYANCE, new ClairvoyanceBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.POCKET_WORKBENCH, new PocketWorkbenchBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.IMBUE_WEAPON, new ImbueWeaponBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SHIELD, new ShieldBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.REPLENISH_HUNGER, new ReplenishHungerBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.HEAL_ALLY, new HealAllyBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.INVIGORATING_PRESENCE, new InvigoratingPresenceBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.OAKFLESH, new OakfleshBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_BLAZE, new SummonBlazeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.RING_OF_FIRE, new RingOfFireBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.DETONATE, new DetonateBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FIRE_RESISTANCE, new FireResistanceBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FIRESKIN, new FireskinBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FLAMING_AXE, new FlamingAxeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.GREATER_FIREBALL, new GreaterFireballBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FLAMING_WEAPON, new FlamingWeaponBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.BLIZZARD, new BlizzardBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_ICE_WRAITH, new SummonIceWraithBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ICE_SHROUD, new IceShroudBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ICE_CHARGE, new IceChargeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FROST_AXE, new FrostAxeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ICE_LANCE, new IceLanceBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FREEZING_WEAPON, new FreezingWeaponBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ICE_SPIKES, new IceSpikesBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.INVOKE_WEATHER, new InvokeWeatherBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CHAIN_LIGHTNING, new ChainLightningBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LIGHTNING_BOLT, new LightningBoltBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_LIGHTNING_WRAITH, new SummonLightningWraithBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.STATIC_AURA, new StaticAuraBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LIGHTNING_DISC, new LightningDiscBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LIGHTNING_PULSE, new LightningPulseBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.MIND_CONTROL, new MindControlBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_WITHER_SKELETON, new SummonWitherSkeletonBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ENTRAPMENT, new EntrapmentBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.WITHER_SKULL, new WitherSkullBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.DARKNESS_ORB, new DarknessOrbBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SHADOW_WARD, new ShadowWardBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.DECAY, new DecayBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CURSE_OF_SOULBINDING, new CurseOfSoulbindingBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.WATER_BREATHING, new WaterBreathingBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.TORNADO, new TornadoBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.GLIDE, new GlideBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_SPIRIT_HORSE, new SummonSpiritHorseBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SPIDER_SWARM, new SpiderSwarmBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SLIME, new SlimeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.COBWEBS, new CobwebsBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.PETRIFY, new PetrifyBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.INVISIBILITY, new InvisibilityBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.LEVITATION, new LevitationBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FORCE_ORB, new ForceOrbBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SPECTRAL_PATHWAY, new SpectralPathwayBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.PHASE_STEP, new PhaseStepBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.VANISHING_BOX, new VanishingBoxBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.DECOY, new DecoyBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CONJURE_ARMOUR, new ConjureArmourBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.GREATER_HEAL, new GreaterHealBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.HEALING_AURA, new HealingAuraBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FORCEFIELD, new ForcefieldBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.IRONFLESH, new IronfleshBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.TRANSIENCE, new TransienceBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.ARCANE_JAMMER, new ArcaneJammerBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.GROUP_HEAL, new GroupHealBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.METEOR, new MeteorBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.FIRE_BREATH, new FireBreathBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_PHOENIX, new SummonMasterCreatureBehavior(true));
        UralteZauberAPI.registerSpellBehavior(SpellIds.ICE_AGE, new IceAgeBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.WALL_OF_FROST, new WallOfFrostBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SUMMON_ICE_GIANT, new SummonMasterCreatureBehavior(false));
        UralteZauberAPI.registerSpellBehavior(SpellIds.HAILSTORM, new HailstormBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.THUNDERSTORM, new ThunderstormBehavior());
    }

    private BuiltInSpellBehaviors() {}
}
