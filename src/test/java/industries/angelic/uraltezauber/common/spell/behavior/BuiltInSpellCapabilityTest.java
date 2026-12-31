package industries.angelic.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.potion.Potion;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.entity.EntityShadowWraith;
import industries.angelic.uraltezauber.common.entity.EntitySilverfishMinion;
import industries.angelic.uraltezauber.common.entity.EntitySpectralGolem;
import industries.angelic.uraltezauber.common.entity.EntityStormElemental;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public class BuiltInSpellCapabilityTest {

    private static final Set<ResourceLocation> ENTITY_ONLY = new HashSet<>(
        Arrays.asList(
            // Cast on the caster's own totem, as they look at it
            SpellIds.FONT_OF_MANA,
            SpellIds.CHARGE,
            SpellIds.EVADE,
            SpellIds.DIVINATION,
            SpellIds.REVERSAL,
            SpellIds.ENRAGE,
            SpellIds.FLIGHT,
            SpellIds.SPECTRAL_PATHWAY,
            SpellIds.PHASE_STEP,
            SpellIds.VANISHING_BOX,
            SpellIds.DECOY,
            SpellIds.CONJURE_ARMOUR,
            SpellIds.TRANSIENCE,
            SpellIds.THUNDERSTORM,
            SpellIds.LEAP,
            SpellIds.TRANSPORTATION,
            SpellIds.SUMMON_SPIRIT_WOLF,
            SpellIds.SIXTH_SENSE,
            SpellIds.BLINK,
            SpellIds.CONJURE_SWORD,
            SpellIds.CONJURE_PICKAXE,
            SpellIds.CONJURE_BOW,
            SpellIds.FLAMING_AXE,
            SpellIds.FROST_AXE,
            SpellIds.CLAIRVOYANCE,
            SpellIds.POCKET_WORKBENCH,
            SpellIds.IMBUE_WEAPON,
            SpellIds.FLAMING_WEAPON,
            SpellIds.FREEZING_WEAPON,
            SpellIds.INVOKE_WEATHER,
            SpellIds.MIND_CONTROL,
            SpellIds.CURSE_OF_SOULBINDING,
            SpellIds.SHIELD,
            SpellIds.SHADOW_WARD,
            SpellIds.GLIDE,
            SpellIds.LEVITATION,
            SpellIds.SUMMON_SPIRIT_HORSE,
            SpellIds.REPLENISH_HUNGER));
    private static final Set<ResourceLocation> DISPENSER_UNSUPPORTED = new HashSet<>(
        Arrays.asList(
            SpellIds.FONT_OF_MANA,
            SpellIds.CHARGE,
            SpellIds.EVADE,
            SpellIds.DIVINATION,
            SpellIds.REVERSAL,
            SpellIds.ENRAGE,
            SpellIds.FLIGHT,
            SpellIds.SPECTRAL_PATHWAY,
            SpellIds.PHASE_STEP,
            SpellIds.VANISHING_BOX,
            SpellIds.DECOY,
            SpellIds.CONJURE_ARMOUR,
            SpellIds.TRANSIENCE,
            SpellIds.THUNDERSTORM,
            SpellIds.LEAP,
            SpellIds.TRANSPORTATION,
            SpellIds.INTIMIDATE,
            SpellIds.SUMMON_SPIRIT_WOLF,
            SpellIds.SIXTH_SENSE,
            SpellIds.BLINK,
            SpellIds.CONJURE_SWORD,
            SpellIds.CONJURE_PICKAXE,
            SpellIds.CONJURE_BOW,
            SpellIds.FLAMING_AXE,
            SpellIds.FROST_AXE,
            SpellIds.CLAIRVOYANCE,
            SpellIds.POCKET_WORKBENCH,
            SpellIds.IMBUE_WEAPON,
            SpellIds.FLAMING_WEAPON,
            SpellIds.FREEZING_WEAPON,
            SpellIds.INVOKE_WEATHER,
            SpellIds.MIND_CONTROL,
            SpellIds.CURSE_OF_SOULBINDING,
            SpellIds.SHIELD,
            SpellIds.SHADOW_WARD,
            SpellIds.GLIDE,
            SpellIds.LEVITATION,
            SpellIds.SUMMON_SPIRIT_HORSE,
            SpellIds.REPLENISH_HUNGER));
    private static final Set<ResourceLocation> NPC_UNSUPPORTED = new HashSet<>(
        Arrays.asList(
            SpellIds.CHARGE,
            SpellIds.EVADE,
            SpellIds.DIVINATION,
            SpellIds.FLIGHT,
            SpellIds.SPECTRAL_PATHWAY,
            SpellIds.PHASE_STEP,
            SpellIds.VANISHING_BOX,
            SpellIds.CONJURE_ARMOUR,
            SpellIds.TRANSIENCE,
            SpellIds.SNOWBALL,
            SpellIds.LEAP,
            SpellIds.LIGHT,
            SpellIds.TRANSPORTATION,
            SpellIds.METAMORPHOSIS,
            SpellIds.GROWTH_AURA,
            SpellIds.SUMMON_SPIRIT_WOLF,
            SpellIds.SIXTH_SENSE,
            SpellIds.DARKVISION,
            SpellIds.CONJURE_SWORD,
            SpellIds.CONJURE_PICKAXE,
            SpellIds.CONJURE_BOW,
            SpellIds.FLAMING_AXE,
            SpellIds.FROST_AXE,
            SpellIds.CLAIRVOYANCE,
            SpellIds.POCKET_WORKBENCH,
            SpellIds.IMBUE_WEAPON,
            SpellIds.FLAMING_WEAPON,
            SpellIds.FREEZING_WEAPON,
            SpellIds.INVOKE_WEATHER,
            SpellIds.MIND_CONTROL,
            SpellIds.CURSE_OF_SOULBINDING,
            SpellIds.WATER_BREATHING,
            SpellIds.SHIELD,
            SpellIds.SHADOW_WARD,
            SpellIds.GLIDE,
            SpellIds.LEVITATION,
            SpellIds.SUMMON_SPIRIT_HORSE,
            SpellIds.REPLENISH_HUNGER,
            SpellIds.HEAL_ALLY));

    @Test
    public void implementedSpellsMatchOfficialNpcAndDispenserFamilies() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        OwnerIdentity owner = OwnerIdentity.of(caster);
        SpellCastOrigin entity = SpellCastOrigin.entity(caster, owner);
        SpellCastOrigin position = SpellCastOrigin.position(world, 1, 2, 3, ForgeDirection.NORTH, owner);

        for (Map.Entry<ResourceLocation, SpellBehavior> entry : behaviors().entrySet()) {
            ResourceLocation id = entry.getKey();
            SpellBehavior behavior = entry.getValue();
            assertEquals(
                id + " NPC capability",
                !NPC_UNSUPPORTED.contains(id),
                behavior.supportsCast(entity, SpellCastSource.NPC));
            assertEquals(
                id + " dispenser capability",
                !DISPENSER_UNSUPPORTED.contains(id),
                behavior.supportsCast(position, SpellCastSource.DISPENSER));
            assertEquals(
                id + " positional command capability",
                !ENTITY_ONLY.contains(id) && !SpellIds.LIGHT.equals(id) && !SpellIds.SNOWBALL.equals(id),
                behavior.supportsCast(position, SpellCastSource.COMMAND));
        }
    }

    private static Map<ResourceLocation, SpellBehavior> behaviors() {
        Map<ResourceLocation, SpellBehavior> behaviors = new LinkedHashMap<>();
        behaviors.put(SpellIds.FROST_BARRIER, new FrostBarrierBehavior());
        behaviors.put(SpellIds.CHARGE, new ChargeBehavior());
        behaviors.put(SpellIds.GRAPPLE, new GrappleBehavior());
        behaviors.put(SpellIds.STORMCLOUD, new MasterConstructBehavior(MasterConstructBehavior.Kind.STORMCLOUD));
        behaviors.put(SpellIds.PARALYSIS, new ParalysisBehavior());
        behaviors.put(
            SpellIds.FROST_STEP,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.frostStep,
                    BuiltInSpellProperties.FROST_STEP_DURATION,
                    BuiltInSpellProperties.FROST_STEP_STRENGTH)));
        behaviors.put(SpellIds.PERMAFROST, new PermafrostBehavior());
        behaviors.put(SpellIds.DISINTEGRATION, new DisintegrationBehavior());
        behaviors.put(SpellIds.COMBUSTION_RUNE, new CombustionRuneBehavior());
        behaviors.put(SpellIds.MINE, new MineBehavior());
        behaviors.put(SpellIds.CONJURE_BLOCK, new ConjureBlockBehavior());
        behaviors.put(
            SpellIds.MUFFLE,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.muffle,
                    BuiltInSpellProperties.MUFFLE_DURATION,
                    BuiltInSpellProperties.MUFFLE_STRENGTH)));
        behaviors.put(
            SpellIds.WARD,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.ward,
                    BuiltInSpellProperties.WARD_DURATION,
                    BuiltInSpellProperties.WARD_STRENGTH)));
        behaviors.put(SpellIds.EVADE, new EvadeBehavior());
        behaviors.put(SpellIds.ICEBALL, new IceballBehavior());
        behaviors.put(SpellIds.BLINDING_FLASH, new UtilityAreaBehavior(UtilityAreaBehavior.Kind.BLINDING_FLASH));
        behaviors.put(SpellIds.REVERSAL, new UtilityRayBehavior(true));
        behaviors.put(SpellIds.ENRAGE, new UtilityAreaBehavior(UtilityAreaBehavior.Kind.ENRAGE));
        behaviors.put(SpellIds.DIVINATION, new DivinationBehavior());
        behaviors
            .put(SpellIds.EMPOWERING_PRESENCE, new UtilityAreaBehavior(UtilityAreaBehavior.Kind.EMPOWERING_PRESENCE));
        behaviors.put(SpellIds.MARK_SACRIFICE, new UtilityRayBehavior(false));
        behaviors.put(SpellIds.MAGIC_MISSILE, new MagicMissileBehavior());
        behaviors.put(SpellIds.IGNITE, new IgniteBehavior());
        behaviors.put(SpellIds.SMOKE_BOMB, new SmokeBombBehavior());
        behaviors.put(SpellIds.FREEZE, new FreezeBehavior());
        behaviors.put(SpellIds.SNOWBALL, new SnowballBehavior());
        behaviors.put(SpellIds.ARC, new ArcBehavior());
        behaviors.put(SpellIds.THUNDERBOLT, new ThunderboltBehavior());
        behaviors.put(SpellIds.SUMMON_ZOMBIE, new SummonZombieBehavior());
        behaviors.put(SpellIds.MIND_TRICK, new MindTrickBehavior());
        behaviors.put(SpellIds.SNARE, new SnareBehavior());
        behaviors.put(SpellIds.DART, new DartBehavior());
        behaviors.put(SpellIds.LEAP, new LeapBehavior());
        behaviors.put(SpellIds.LIGHT, new LightBehavior());
        behaviors.put(SpellIds.HEAL, new HealBehavior());
        behaviors.put(SpellIds.TELEKINESIS, new TelekinesisBehavior());
        behaviors.put(SpellIds.FLAME_RAY, new FlameRayBehavior());
        behaviors.put(SpellIds.CURE_EFFECTS, new CureEffectsBehavior());
        behaviors.put(SpellIds.TRANSPORTATION, new TransportationBehavior());
        behaviors.put(SpellIds.FIREBALL, new FireballBehavior());
        behaviors.put(SpellIds.FIREBOMB, new FirebombBehavior());
        behaviors.put(SpellIds.FIRE_SIGIL, new FireSigilBehavior());
        behaviors.put(SpellIds.FIREBOLT, new FireboltBehavior());
        behaviors.put(SpellIds.POCKET_FURNACE, new PocketFurnaceBehavior());
        behaviors.put(SpellIds.FROST_RAY, new FrostRayBehavior());
        behaviors.put(SpellIds.SUMMON_SNOW_GOLEM, new SummonSnowGolemBehavior());
        behaviors.put(SpellIds.ICE_SHARD, new IceShardBehavior());
        behaviors.put(SpellIds.ICE_STATUE, new IceStatueBehavior());
        behaviors.put(SpellIds.FROST_SIGIL, new FrostSigilBehavior());
        behaviors.put(SpellIds.LIGHTNING_RAY, new LightningRayBehavior());
        behaviors.put(SpellIds.SPARK_BOMB, new SparkBombBehavior());
        behaviors.put(SpellIds.HOMING_SPARK, new HomingSparkBehavior());
        behaviors.put(SpellIds.LIGHTNING_SIGIL, new LightningSigilBehavior());
        behaviors.put(SpellIds.LIGHTNING_ARROW, new LightningArrowBehavior());
        behaviors.put(SpellIds.LIFE_DRAIN, new LifeDrainBehavior());
        behaviors.put(SpellIds.SUMMON_SKELETON, new SummonSkeletonBehavior());
        behaviors.put(SpellIds.METAMORPHOSIS, new MetamorphosisBehavior());
        behaviors.put(SpellIds.WITHER, new WitherBehavior());
        behaviors.put(SpellIds.INTIMIDATE, new IntimidateBehavior());
        behaviors.put(SpellIds.BANISH, new BanishBehavior());
        behaviors.put(SpellIds.POISON, new PoisonBehavior());
        behaviors.put(SpellIds.GROWTH_AURA, new GrowthAuraBehavior());
        behaviors.put(SpellIds.BUBBLE, new BubbleBehavior());
        behaviors.put(SpellIds.WHIRLWIND, new WhirlwindBehavior());
        behaviors.put(SpellIds.POISON_BOMB, new PoisonBombBehavior());
        behaviors.put(SpellIds.SUMMON_SPIRIT_WOLF, new SummonSpiritWolfBehavior());
        behaviors.put(SpellIds.SIXTH_SENSE, new SixthSenseBehavior());
        behaviors.put(SpellIds.DARKVISION, new DarkvisionBehavior());
        behaviors.put(SpellIds.BLINK, new BlinkBehavior());
        behaviors.put(SpellIds.AGILITY, new AgilityBehavior());
        behaviors.put(SpellIds.CONJURE_SWORD, new ConjureSwordBehavior());
        behaviors.put(SpellIds.CONJURE_PICKAXE, new ConjurePickaxeBehavior());
        behaviors.put(SpellIds.CONJURE_BOW, new ConjureBowBehavior());
        behaviors.put(SpellIds.FORCE_ARROW, new ForceArrowBehavior());
        behaviors.put(SpellIds.CLAIRVOYANCE, new ClairvoyanceBehavior());
        behaviors.put(SpellIds.POCKET_WORKBENCH, new PocketWorkbenchBehavior());
        behaviors.put(SpellIds.IMBUE_WEAPON, new ImbueWeaponBehavior());
        behaviors.put(SpellIds.SHIELD, new ShieldBehavior());
        behaviors.put(SpellIds.REPLENISH_HUNGER, new ReplenishHungerBehavior());
        behaviors.put(SpellIds.HEAL_ALLY, new HealAllyBehavior());
        behaviors.put(SpellIds.INVIGORATING_PRESENCE, new InvigoratingPresenceBehavior());
        behaviors.put(SpellIds.OAKFLESH, new OakfleshBehavior());
        behaviors.put(SpellIds.SUMMON_BLAZE, new SummonBlazeBehavior());
        behaviors.put(SpellIds.RING_OF_FIRE, new RingOfFireBehavior());
        behaviors.put(SpellIds.DETONATE, new DetonateBehavior());
        behaviors.put(SpellIds.FIRE_RESISTANCE, new FireResistanceBehavior());
        behaviors.put(SpellIds.FIRESKIN, new FireskinBehavior());
        behaviors.put(SpellIds.FLAMING_AXE, new FlamingAxeBehavior());
        behaviors.put(SpellIds.GREATER_FIREBALL, new GreaterFireballBehavior());
        behaviors.put(SpellIds.FLAMING_WEAPON, new FlamingWeaponBehavior());
        behaviors.put(SpellIds.BLIZZARD, new BlizzardBehavior());
        behaviors.put(SpellIds.SUMMON_ICE_WRAITH, new SummonIceWraithBehavior());
        behaviors.put(SpellIds.ICE_SHROUD, new IceShroudBehavior());
        behaviors.put(SpellIds.ICE_CHARGE, new IceChargeBehavior());
        behaviors.put(SpellIds.FROST_AXE, new FrostAxeBehavior());
        behaviors.put(SpellIds.ICE_LANCE, new IceLanceBehavior());
        behaviors.put(SpellIds.FREEZING_WEAPON, new FreezingWeaponBehavior());
        behaviors.put(SpellIds.ICE_SPIKES, new IceSpikesBehavior());
        behaviors.put(SpellIds.INVOKE_WEATHER, new InvokeWeatherBehavior());
        behaviors.put(SpellIds.CHAIN_LIGHTNING, new ChainLightningBehavior());
        behaviors.put(SpellIds.LIGHTNING_BOLT, new LightningBoltBehavior());
        behaviors.put(SpellIds.SUMMON_LIGHTNING_WRAITH, new SummonLightningWraithBehavior());
        behaviors.put(SpellIds.STATIC_AURA, new StaticAuraBehavior());
        behaviors.put(SpellIds.LIGHTNING_DISC, new LightningDiscBehavior());
        behaviors.put(SpellIds.LIGHTNING_PULSE, new LightningPulseBehavior());
        behaviors.put(SpellIds.MIND_CONTROL, new MindControlBehavior());
        behaviors.put(SpellIds.SUMMON_WITHER_SKELETON, new SummonWitherSkeletonBehavior());
        behaviors.put(SpellIds.ENTRAPMENT, new EntrapmentBehavior());
        behaviors.put(SpellIds.WITHER_SKULL, new WitherSkullBehavior());
        behaviors.put(SpellIds.DARKNESS_ORB, new DarknessOrbBehavior());
        behaviors.put(SpellIds.SHADOW_WARD, new ShadowWardBehavior());
        behaviors.put(SpellIds.DECAY, new DecayBehavior());
        behaviors.put(SpellIds.CURSE_OF_SOULBINDING, new CurseOfSoulbindingBehavior());
        behaviors.put(SpellIds.WATER_BREATHING, new WaterBreathingBehavior());
        behaviors.put(SpellIds.TORNADO, new TornadoBehavior());
        behaviors.put(SpellIds.GLIDE, new GlideBehavior());
        behaviors.put(SpellIds.SUMMON_SPIRIT_HORSE, new SummonSpiritHorseBehavior());
        behaviors.put(SpellIds.SPIDER_SWARM, new SpiderSwarmBehavior());
        behaviors.put(SpellIds.SLIME, new SlimeBehavior());
        behaviors.put(SpellIds.COBWEBS, new CobwebsBehavior());
        behaviors.put(SpellIds.PETRIFY, new PetrifyBehavior());
        behaviors.put(SpellIds.INVISIBILITY, new InvisibilityBehavior());
        behaviors.put(SpellIds.LEVITATION, new LevitationBehavior());
        behaviors.put(SpellIds.FORCE_ORB, new ForceOrbBehavior());
        behaviors.put(SpellIds.SPECTRAL_PATHWAY, new SpectralPathwayBehavior());
        behaviors.put(SpellIds.PHASE_STEP, new PhaseStepBehavior());
        behaviors.put(SpellIds.VANISHING_BOX, new VanishingBoxBehavior());
        behaviors.put(SpellIds.DECOY, new DecoyBehavior());
        behaviors.put(SpellIds.CONJURE_ARMOUR, new ConjureArmourBehavior());
        behaviors.put(SpellIds.GREATER_HEAL, new GreaterHealBehavior());
        behaviors.put(SpellIds.HEALING_AURA, new HealingAuraBehavior());
        behaviors.put(SpellIds.FORCEFIELD, new ForcefieldBehavior());
        behaviors.put(SpellIds.IRONFLESH, new IronfleshBehavior());
        behaviors.put(SpellIds.TRANSIENCE, new TransienceBehavior());
        behaviors.put(SpellIds.ARCANE_JAMMER, new ArcaneJammerBehavior());
        behaviors.put(SpellIds.GROUP_HEAL, new GroupHealBehavior());
        behaviors.put(SpellIds.METEOR, new MeteorBehavior());
        behaviors.put(SpellIds.FIRE_BREATH, new FireBreathBehavior());
        behaviors.put(SpellIds.SUMMON_PHOENIX, new SummonMasterCreatureBehavior(true));
        behaviors.put(SpellIds.ICE_AGE, new IceAgeBehavior());
        behaviors.put(SpellIds.WALL_OF_FROST, new WallOfFrostBehavior());
        behaviors.put(SpellIds.SUMMON_ICE_GIANT, new SummonMasterCreatureBehavior(false));
        behaviors.put(SpellIds.HAILSTORM, new HailstormBehavior());
        behaviors.put(SpellIds.THUNDERSTORM, new ThunderstormBehavior());
        behaviors.put(SpellIds.LIGHTNING_HAMMER, new MasterConstructBehavior(MasterConstructBehavior.Kind.HAMMER));
        behaviors.put(SpellIds.LIGHTNING_WEB, new LightningWebBehavior());
        behaviors
            .put(SpellIds.SUMMON_STORM_ELEMENTAL, new SummonMasterCreatureBehavior(EntityStormElemental::new, false));
        behaviors.put(SpellIds.PLAGUE_OF_DARKNESS, new MasterAreaBehavior(MasterAreaBehavior.Kind.PLAGUE));
        behaviors.put(SpellIds.SUMMON_SKELETON_LEGION, new SummonSkeletonBehavior());
        behaviors.put(SpellIds.SUMMON_SHADOW_WRAITH, new SummonMasterCreatureBehavior(EntityShadowWraith::new, false));
        behaviors.put(SpellIds.FORESTS_CURSE, new MasterAreaBehavior(MasterAreaBehavior.Kind.FORESTS_CURSE));
        behaviors.put(SpellIds.FLIGHT, new FlightBehavior());
        behaviors.put(SpellIds.SILVERFISH_SWARM, new SummonMasterCreatureBehavior(EntitySilverfishMinion::new, false));
        behaviors.put(SpellIds.EARTHQUAKE, new EarthquakeBehavior());
        behaviors.put(SpellIds.BLACK_HOLE, new MasterConstructBehavior(MasterConstructBehavior.Kind.BLACK_HOLE));
        behaviors.put(SpellIds.SHOCKWAVE, new MasterAreaBehavior(MasterAreaBehavior.Kind.SHOCKWAVE));
        behaviors.put(SpellIds.SUMMON_IRON_GOLEM, new SummonMasterCreatureBehavior(EntitySpectralGolem::new, false));
        behaviors.put(SpellIds.ARROW_RAIN, new MasterConstructBehavior(MasterConstructBehavior.Kind.ARROW_RAIN));
        behaviors.put(
            SpellIds.DIAMONDFLESH,
            new ConfiguredBuffBehavior(
                new ConfiguredBuffBehavior.Effect(
                    () -> ModPotions.diamondflesh,
                    BuiltInSpellProperties.DIAMONDFLESH_DURATION,
                    BuiltInSpellProperties.DIAMONDFLESH_STRENGTH)));
        behaviors.put(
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
        behaviors.put(SpellIds.FONT_OF_MANA, new FontOfManaBehavior());
        return behaviors;
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "built-in-spell-capability-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        protected IChunkProvider createChunkProvider() {
            return null;
        }

        @Override
        protected int func_152379_p() {
            return 0;
        }

        @Override
        public Entity getEntityByID(int id) {
            return null;
        }
    }
}
