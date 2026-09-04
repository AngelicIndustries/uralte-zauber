package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class BuiltInSpellCapabilityTest {

    private static final Set<ResourceLocation> ENTITY_ONLY = new HashSet<>(
        Arrays.asList(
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
