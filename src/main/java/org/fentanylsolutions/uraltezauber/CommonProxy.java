package org.fentanylsolutions.uraltezauber;

import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.api.metamorphosis.MetamorphosisRegistry;
import org.fentanylsolutions.uraltezauber.api.wand.BuiltInWandUpgrades;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeRegistry;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.casting.ContinuousSpellSessions;
import org.fentanylsolutions.uraltezauber.common.casting.DispenserCasting;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.clairvoyance.ClairvoyancePath;
import org.fentanylsolutions.uraltezauber.common.command.CommandCastSpell;
import org.fentanylsolutions.uraltezauber.common.command.CommandDebugHurt;
import org.fentanylsolutions.uraltezauber.common.command.CommandDiscoverSpell;
import org.fentanylsolutions.uraltezauber.common.command.CommandGameTest;
import org.fentanylsolutions.uraltezauber.common.command.CommandSpellBook;
import org.fentanylsolutions.uraltezauber.common.command.CommandSpellScroll;
import org.fentanylsolutions.uraltezauber.common.command.CommandWand;
import org.fentanylsolutions.uraltezauber.common.compat.CompatManager;
import org.fentanylsolutions.uraltezauber.common.effect.DecayEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.EnrageEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.FearEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.FireskinEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.FrostEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.IceShroudEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.MindControlEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.MindTrickEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.OakfleshEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.ShadowWardEventHandler;
import org.fentanylsolutions.uraltezauber.common.effect.SoulbindingEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.StaticAuraEffectHandler;
import org.fentanylsolutions.uraltezauber.common.enchantment.ImbuementEventHandler;
import org.fentanylsolutions.uraltezauber.common.enchantment.ModEnchantments;
import org.fentanylsolutions.uraltezauber.common.entity.EntityBlizzard;
import org.fentanylsolutions.uraltezauber.common.entity.EntityBubbleEventHandler;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDarknessOrb;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDart;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDecay;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFirebolt;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFrostSigil;
import org.fentanylsolutions.uraltezauber.common.entity.EntityHomingSpark;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceWraith;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningArrow;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningDisc;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningSigil;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningWraith;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicMissile;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPocketFurnace;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySkeletonMinion;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySnowGolemMinion;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpiderMinion;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpiritHorse;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpiritWolf;
import org.fentanylsolutions.uraltezauber.common.entity.EntityThunderbolt;
import org.fentanylsolutions.uraltezauber.common.entity.EntityTornado;
import org.fentanylsolutions.uraltezauber.common.entity.EntityZombieMinion;
import org.fentanylsolutions.uraltezauber.common.entity.ModEntities;
import org.fentanylsolutions.uraltezauber.common.entity.SpellLightningEventHandler;
import org.fentanylsolutions.uraltezauber.common.entity.SpellWitherSkullExplosionHandler;
import org.fentanylsolutions.uraltezauber.common.entity.VanillaFireballReplacement;
import org.fentanylsolutions.uraltezauber.common.item.ArtefactEventHandler;
import org.fentanylsolutions.uraltezauber.common.item.ConjuredItemEventHandler;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.item.WizardArmourEventHandler;
import org.fentanylsolutions.uraltezauber.common.metamorphosis.BuiltInMetamorphoses;
import org.fentanylsolutions.uraltezauber.common.minion.SummonedCreatureEventHandler;
import org.fentanylsolutions.uraltezauber.common.network.PacketPlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.network.PacketSpellGlyphData;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellEventHandler;
import org.fentanylsolutions.uraltezauber.common.recipe.ModRecipes;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.behavior.BuiltInSpellBehaviors;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityEventHandler;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;
import org.fentanylsolutions.uraltezauber.common.statue.MultipartEntitySupport;
import org.fentanylsolutions.uraltezauber.common.wand.WandUpgradeEventHandler;
import org.fentanylsolutions.uraltezauber.common.world.CrystalFlowerBonemealHandler;
import org.fentanylsolutions.uraltezauber.common.world.CrystalFlowerWorldGenerator;
import org.fentanylsolutions.uraltezauber.common.world.CrystalOreWorldGenerator;
import org.fentanylsolutions.uraltezauber.config.DebugConfig;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.config.WorldgenConfig;
import org.fentanylsolutions.uraltezauber.gametest.AmuletGameTests;
import org.fentanylsolutions.uraltezauber.gametest.CharmGameTests;
import org.fentanylsolutions.uraltezauber.gametest.DimDoorsGameTests;
import org.fentanylsolutions.uraltezauber.gametest.GameTestRunner;
import org.fentanylsolutions.uraltezauber.gametest.GameTests;
import org.fentanylsolutions.uraltezauber.gametest.OpenBlocksGameTests;
import org.fentanylsolutions.uraltezauber.gametest.RiftSpellGameTests;
import org.fentanylsolutions.uraltezauber.gametest.SpectralWarpDoorGameTests;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import baubles.api.expanded.BaubleExpandedSlots;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.GameRegistry;

public class CommonProxy {

    public void handleTimeDilation(int dimension, long time, java.util.Map<Integer, Integer> intervals) {}

    public void handlePossessionState(int dimension, int player, int body) {}

    public void handlePossessionMotion(int dimension, int body, int sequence,
        org.fentanylsolutions.uraltezauber.common.spell.PossessionMovement.Snapshot snapshot) {}

    public void predictPossessionMovement(net.minecraft.entity.EntityLivingBase body) {}

    public void timeDilationParticle(net.minecraft.entity.Entity entity) {}

    public void dragonFireballTrail(
        org.fentanylsolutions.uraltezauber.common.entity.EntityDragonSpellFireball fireball) {}

    public void updateTotem(org.fentanylsolutions.uraltezauber.common.entity.EntitySpellTotem totem) {}

    public void shulkerTrail(org.fentanylsolutions.uraltezauber.common.entity.EntitySpellShulkerBullet bullet) {}

    public void updateStormcloud(org.fentanylsolutions.uraltezauber.common.entity.EntityStormcloud cloud) {}

    public void updateZombiePortal(org.fentanylsolutions.uraltezauber.common.entity.EntityZombiePortal portal) {}

    public void boulderParticles(org.fentanylsolutions.uraltezauber.common.entity.EntitySpellBoulder boulder,
        int count) {}

    public void updateParalysis(net.minecraft.entity.EntityLivingBase living) {}

    public void updateFrostStep(net.minecraft.entity.EntityLivingBase living) {}

    public void updateGrappleTether(org.fentanylsolutions.uraltezauber.common.entity.EntityGrappleTether tether) {}

    public void releaseGrappleTether(org.fentanylsolutions.uraltezauber.common.entity.EntityGrappleTether tether) {}

    public void handleChargeState(int entityId, int ticks, double speed) {}

    public void handleContainmentAnchor(int dimension, double x, double y, double z) {}

    public void handleArcaneLockState(int dimension, int x, int y, int z, boolean locked) {}

    public void handleArcaneLockPulse(int dimension, int x, int y, int z) {}

    public void handleArcaneLockTransition(int dimension, int x, int y, int z, boolean locked) {}

    public void handleMobileArcaneLock(int dimension, int entityId, UUID uuid, int action) {}

    public void spawnIceballTrail(org.fentanylsolutions.uraltezauber.common.entity.EntityIceball ball) {}

    public void preInit(FMLPreInitializationEvent event) {
        try {
            ConfigurationManager.registerConfig(GameplayConfig.class);
            ConfigurationManager.registerConfig(org.fentanylsolutions.uraltezauber.config.ArmourConfig.class);
            ConfigurationManager.registerConfig(WorldgenConfig.class);
            ConfigurationManager.registerConfig(DebugConfig.class);
            ConfigurationManager.registerConfig(org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig.class);
            ConfigurationManager.registerConfig(org.fentanylsolutions.uraltezauber.config.MagicConfig.class);
            ConfigurationManager.registerConfig(org.fentanylsolutions.uraltezauber.config.FireballConfig.class);
            ConfigurationManager.registerConfig(org.fentanylsolutions.uraltezauber.config.ForcefieldConfig.class);
            ConfigurationManager.registerConfig(org.fentanylsolutions.uraltezauber.config.MagicStageConfig.class);
            ConfigurationManager.registerConfig(org.fentanylsolutions.uraltezauber.config.MagicProgressionConfig.class);
        } catch (ConfigException exception) {
            throw new IllegalStateException("Unable to register Uralte Zauber configuration", exception);
        }
        BaubleExpandedSlots.tryAssignSlotsUpToMinimum(BaubleExpandedSlots.charmType, 1);
        BuiltInWandUpgrades.register();
        BuiltInMetamorphoses.register();
        ModPotions.register();
        ModEnchantments.register();
        ModItems.register();
        ModBlocks.register();
        ModRecipes.register();
        ModEntities.register();
        GameRegistry.registerWorldGenerator(CrystalOreWorldGenerator.INSTANCE, 0);
        GameRegistry.registerWorldGenerator(CrystalFlowerWorldGenerator.INSTANCE, 0);
        BuiltInSpellBehaviors.register();
        CompatManager.preInit();
        SpellDataManager.prepare(event.getModConfigurationDirectory());
        UralteZauber.LOG.info("I am {} at version {}", UralteZauber.MODNAME, Tags.VERSION);
    }

    public void init(FMLInitializationEvent event) {
        SpellDataManager.loadInitialSnapshot();
        ContinuousSpellSessions.init();
        DispenserCasting.init();
        SpellCasting.behaviors()
            .freeze();
        WandUpgradeRegistry.freeze();
        MetamorphosisRegistry.freeze();
        UralteZauberNetwork.init();
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.spell.TimeDilation.INSTANCE);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.spell.Possession.INSTANCE);
        org.fentanylsolutions.uraltezauber.common.spell.Possession.init();
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(org.fentanylsolutions.uraltezauber.common.spell.Possession.INSTANCE);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.spell.Resurrection.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(org.fentanylsolutions.uraltezauber.common.spell.Resurrection.INSTANCE);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.spell.TimeAcceleration.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(org.fentanylsolutions.uraltezauber.common.spell.TimeAcceleration.INSTANCE);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.protection.ArcaneLocks.INSTANCE);
        MinecraftForge.EVENT_BUS
            .register(org.fentanylsolutions.uraltezauber.common.protection.MobileArcaneLocks.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ModPotions.containment);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.spell.ChargeMovement.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(org.fentanylsolutions.uraltezauber.common.spell.ChargeMovement.INSTANCE);
        CompatManager.init();
        MinecraftForge.EVENT_BUS.register(PlayerSpellEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.magic.MagicEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.magic.MagicForce.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FrostEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FearEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(MindTrickEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(MindControlEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(EnrageEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(OakfleshEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS
            .register(org.fentanylsolutions.uraltezauber.common.effect.UtilityMagicEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS
            .register(org.fentanylsolutions.uraltezauber.common.effect.DefensiveMagicEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FireskinEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(IceShroudEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(StaticAuraEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ShadowWardEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(DecayEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SoulbindingEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(WandUpgradeEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(WizardArmourEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ArtefactEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.item.AmuletEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.item.AmuletCasting.INSTANCE);
        MinecraftForge.EVENT_BUS.register(org.fentanylsolutions.uraltezauber.common.item.AmuletResurrection.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(org.fentanylsolutions.uraltezauber.common.item.AmuletResurrection.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(org.fentanylsolutions.uraltezauber.common.item.AmuletCasting.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(org.fentanylsolutions.uraltezauber.common.item.CharmCasting.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(org.fentanylsolutions.uraltezauber.common.item.AmuletEffects.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(ArtefactEventHandler.INSTANCE);
        GameTests.register(AmuletGameTests.class);
        GameTests.register(CharmGameTests.class);
        GameTests.register(org.fentanylsolutions.uraltezauber.gametest.MagicGameTests.class);
        if (cpw.mods.fml.common.Loader.isModLoaded("dimdoors")) {
            GameTests.register(DimDoorsGameTests.class);
            GameTests.register(SpectralWarpDoorGameTests.class);
            GameTests.register(RiftSpellGameTests.class);
        }
        if (cpw.mods.fml.common.Loader.isModLoaded("OpenBlocks")) GameTests.register(OpenBlocksGameTests.class);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new GameTestRunner.TickHandler());
        MinecraftForge.EVENT_BUS.register(CrystalFlowerBonemealHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(VanillaFireballReplacement.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FrozenEntityEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(EntityBubbleEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SpellLightningEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SpellWitherSkullExplosionHandler.INSTANCE);
        MinecraftForge.EVENT_BUS
            .register(org.fentanylsolutions.uraltezauber.common.entity.ForcefieldEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ConjuredItemEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ImbuementEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SummonedCreatureEventHandler.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(PlayerSpellEventHandler.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(org.fentanylsolutions.uraltezauber.common.magic.MagicEventHandler.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(FrozenEntityEventHandler.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(ConjuredItemEventHandler.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(ImbuementEventHandler.INSTANCE);
    }

    public void postInit(FMLPostInitializationEvent event) {}

    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandCastSpell());
        event.registerServerCommand(new CommandDiscoverSpell());
        event.registerServerCommand(new CommandSpellBook());
        event.registerServerCommand(new CommandSpellScroll());
        event.registerServerCommand(new CommandWand());
        event.registerServerCommand(new org.fentanylsolutions.uraltezauber.common.command.CommandMagic());
        if (UralteZauber.isDebugMode()) event.registerServerCommand(new CommandDebugHurt());
        if (UralteZauber.areGameTestsEnabled()) event.registerServerCommand(new CommandGameTest());
    }

    public void handleServerHello(int protocolVersion, String spellDataHash) {
        throw new IllegalStateException("Received a server handshake on the physical server");
    }

    public void handlePlayerSpellData(PacketPlayerSpellData message) {}

    public void handleSpellGlyphData(PacketSpellGlyphData message) {}

    public void openSpellBook(ItemStack stack) {}

    public EntityPlayer getClientPlayer() {
        return null;
    }

    public void playWorkbenchFeedback(float pitch) {}

    public void spawnMagicMissileTrail(EntityMagicMissile missile) {}

    public void spawnMagicMissileImpact(EntityMagicMissile missile, MovingObjectPosition impact) {}

    public void spawnMagicFireballTrail(EntityMagicFireball fireball) {}

    public void spawnMagicFireballFluidReaction(EntityMagicFireball fireball) {}

    public void spawnFireboltTrail(EntityFirebolt firebolt) {}

    public void spawnFireboltImpact(EntityFirebolt firebolt) {}

    public void spawnPocketFurnaceAmbient(EntityPocketFurnace furnace) {}

    public void spawnPocketFurnaceCompletion(EntityPocketFurnace furnace) {}

    public void spawnThunderboltTrail(EntityThunderbolt thunderbolt) {}

    public void spawnThunderboltImpact(EntityThunderbolt thunderbolt) {}

    public void spawnHomingSparkImpact(EntityHomingSpark spark) {}

    public void spawnDartTrail(EntityDart dart) {}

    public void spawnDartDespawn(EntityDart dart, int hitSide) {}

    public void spawnMinionAmbientParticle(EntityZombieMinion minion) {}

    public void spawnDecoyTransition(net.minecraft.entity.EntityLivingBase decoy) {}

    public void playForcefieldAmbient(org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield field) {}

    public void playTimeBubbleAmbient(org.fentanylsolutions.uraltezauber.common.entity.EntityTimeBubble bubble) {}

    public void spawnIceGiantParticles(net.minecraft.entity.EntityLivingBase giant, boolean transition) {}

    public void spawnGreaterWraithParticles(org.fentanylsolutions.uraltezauber.common.entity.EntityGreaterWraith wraith,
        boolean transition) {}

    public void spawnSpectralGolemParticles(net.minecraft.entity.EntityLivingBase golem) {}

    public void spawnHammerParticles(org.fentanylsolutions.uraltezauber.common.entity.EntityLightningHammer hammer) {}

    public void spawnEarthquakeParticles(org.fentanylsolutions.uraltezauber.common.entity.EntityEarthquake quake) {}

    public void spawnHealingAuraParticles(org.fentanylsolutions.uraltezauber.common.entity.EntityHealingAura aura) {}

    public void spawnSkeletonMinionAmbientParticle(EntitySkeletonMinion minion) {}

    public void spawnSnowGolemAmbientParticle(EntitySnowGolemMinion minion) {}

    public void spawnSnowGolemTransitionParticle(EntitySnowGolemMinion minion) {}

    public void spawnSnowGolemTransition(EntitySnowGolemMinion minion, boolean arrival) {}

    public void spawnSpiritWolfAppearance(EntitySpiritWolf wolf) {}

    public void spawnSpiritWolfAmbientParticle(EntitySpiritWolf wolf) {}

    public void spawnSpiritHorseAppearance(EntitySpiritHorse horse) {}

    public void spawnSpiritHorseAmbientParticle(EntitySpiritHorse horse) {}

    public void spawnSpiderMinionTransition(EntitySpiderMinion minion) {}

    public void spawnSpiderMinionAmbientParticle(EntitySpiderMinion minion) {}

    public void spawnFrostSigilAmbientParticle(EntityFrostSigil sigil) {}

    public void spawnLightningSigilAmbientParticle(EntityLightningSigil sigil) {}

    public void spawnLightningArrowTrail(EntityLightningArrow arrow) {}

    public void spawnFlamecatcherTrail(
        org.fentanylsolutions.uraltezauber.common.entity.EntityFlamecatcherArrow arrow) {}

    public void spawnLightningDiscTrail(EntityLightningDisc disc) {}

    public void spawnDarknessOrbTrail(EntityDarknessOrb orb) {}

    public void spawnDecayAmbientParticle(EntityDecay decay) {}

    public void spawnBlizzardParticles(EntityBlizzard blizzard) {}

    public void spawnTornadoParticles(EntityTornado tornado) {}

    public void spawnIceWraithAmbientParticles(EntityIceWraith wraith) {}

    public void spawnIceWraithTransition(EntityIceWraith wraith) {}

    public void spawnLightningWraithAmbientParticles(EntityLightningWraith wraith) {}

    public void spawnLightningWraithTransition(EntityLightningWraith wraith) {}

    public void spawnIceShroudAmbient(EntityLivingBase entity) {}

    public void spawnStaticAuraAmbient(EntityLivingBase entity) {}

    public void spawnCrystalFlowerSparkle(World world, double x, double y, double z, float red, float green, float blue,
        int lifetime) {}

    public void spawnTransportationCirclePreview(World world, int centreX, int y, int centreZ) {}

    public void spawnReceptacleParticles(World world, double x, double y, double z,
        org.fentanylsolutions.uraltezauber.api.spell.SpellElement element) {}

    public void spawnImbuementEffect(org.fentanylsolutions.uraltezauber.common.tile.TileEntityImbuementAltar altar) {}

    public void handleSpellRayEffect(ResourceLocation effectId, Vec3 origin, Vec3 direction, double distance,
        int casterEntityId, int targetEntityId) {}

    public void handleSpellEntityEffect(ResourceLocation effectId, int entityId, double x, double y, double z) {}

    public void handleSpellAreaEffect(ResourceLocation effectId, double x, double y, double z, double radius) {}

    public void handleStatusMessage(String translationKey) {}

    public void handleRiftCores() {}

    public void handleMagicStats(org.fentanylsolutions.uraltezauber.common.network.PacketMagicStats message) {}

    public void openMagicEditor() {}

    public void handleResurrectionStatus(int entityId, int remaining) {}

    public void handleBombEffect(ResourceLocation effectId, double x, double y, double z, float blastMultiplier,
        int[] secondaryTargetIds) {}

    public void handleTransportationEffect(int x, int y, int z, int dismountEntityId) {}

    public void handleClairvoyancePath(ClairvoyancePath path, int durationTicks) {}

    public void handleContinuousCastState(int casterEntityId, ResourceLocation spellId, boolean casting) {}

    public void handlePositionalContinuousCastState(UUID sessionId, ResourceLocation spellId, double x, double y,
        double z, boolean casting) {}

    public void handleWandUseState(ResourceLocation spellId, int chargeTicks, boolean active) {}

    public void handleFrozenEntityState(int entityId, FrozenEntityState.Snapshot snapshot,
        java.util.List<MultipartEntitySupport.PartSnapshot> partSnapshots) {}

}
