package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class BuiltInSpellBehaviors {

    public static void register() {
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
    }

    private BuiltInSpellBehaviors() {}
}
