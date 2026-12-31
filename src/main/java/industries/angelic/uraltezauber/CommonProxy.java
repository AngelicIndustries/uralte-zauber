package industries.angelic.uraltezauber;

import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Property;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import baubles.api.expanded.BaubleExpandedSlots;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.uraltezauber.api.metamorphosis.MetamorphosisRegistry;
import industries.angelic.uraltezauber.api.wand.BuiltInWandUpgrades;
import industries.angelic.uraltezauber.api.wand.WandUpgradeRegistry;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.casting.ContinuousSpellSessions;
import industries.angelic.uraltezauber.common.casting.DispenserCasting;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.clairvoyance.ClairvoyancePath;
import industries.angelic.uraltezauber.common.command.CommandCastSpell;
import industries.angelic.uraltezauber.common.command.CommandDebugHurt;
import industries.angelic.uraltezauber.common.command.CommandDiscoverSpell;
import industries.angelic.uraltezauber.common.command.CommandGameTest;
import industries.angelic.uraltezauber.common.command.CommandSpellBook;
import industries.angelic.uraltezauber.common.command.CommandSpellScroll;
import industries.angelic.uraltezauber.common.command.CommandWand;
import industries.angelic.uraltezauber.common.compat.CompatManager;
import industries.angelic.uraltezauber.common.effect.DecayEffectHandler;
import industries.angelic.uraltezauber.common.effect.EnrageEffectHandler;
import industries.angelic.uraltezauber.common.effect.FearEffectHandler;
import industries.angelic.uraltezauber.common.effect.FireskinEffectHandler;
import industries.angelic.uraltezauber.common.effect.FrostEffectHandler;
import industries.angelic.uraltezauber.common.effect.IceShroudEffectHandler;
import industries.angelic.uraltezauber.common.effect.MindControlEffectHandler;
import industries.angelic.uraltezauber.common.effect.MindTrickEffectHandler;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.effect.OakfleshEffectHandler;
import industries.angelic.uraltezauber.common.effect.ShadowWardEventHandler;
import industries.angelic.uraltezauber.common.effect.SoulbindingEffectHandler;
import industries.angelic.uraltezauber.common.effect.StaticAuraEffectHandler;
import industries.angelic.uraltezauber.common.enchantment.ImbuementEventHandler;
import industries.angelic.uraltezauber.common.enchantment.ModEnchantments;
import industries.angelic.uraltezauber.common.entity.EntityBlizzard;
import industries.angelic.uraltezauber.common.entity.EntityBubbleEventHandler;
import industries.angelic.uraltezauber.common.entity.EntityDarknessOrb;
import industries.angelic.uraltezauber.common.entity.EntityDart;
import industries.angelic.uraltezauber.common.entity.EntityDecay;
import industries.angelic.uraltezauber.common.entity.EntityFirebolt;
import industries.angelic.uraltezauber.common.entity.EntityFrostSigil;
import industries.angelic.uraltezauber.common.entity.EntityHomingSpark;
import industries.angelic.uraltezauber.common.entity.EntityIceWraith;
import industries.angelic.uraltezauber.common.entity.EntityLightningArrow;
import industries.angelic.uraltezauber.common.entity.EntityLightningDisc;
import industries.angelic.uraltezauber.common.entity.EntityLightningSigil;
import industries.angelic.uraltezauber.common.entity.EntityLightningWraith;
import industries.angelic.uraltezauber.common.entity.EntityMagicFireball;
import industries.angelic.uraltezauber.common.entity.EntityMagicMissile;
import industries.angelic.uraltezauber.common.entity.EntityPocketFurnace;
import industries.angelic.uraltezauber.common.entity.EntitySkeletonMinion;
import industries.angelic.uraltezauber.common.entity.EntitySnowGolemMinion;
import industries.angelic.uraltezauber.common.entity.EntitySpiderMinion;
import industries.angelic.uraltezauber.common.entity.EntitySpiritHorse;
import industries.angelic.uraltezauber.common.entity.EntitySpiritWolf;
import industries.angelic.uraltezauber.common.entity.EntityThunderbolt;
import industries.angelic.uraltezauber.common.entity.EntityTornado;
import industries.angelic.uraltezauber.common.entity.EntityZombieMinion;
import industries.angelic.uraltezauber.common.entity.ModEntities;
import industries.angelic.uraltezauber.common.entity.SpellLightningEventHandler;
import industries.angelic.uraltezauber.common.entity.SpellWitherSkullExplosionHandler;
import industries.angelic.uraltezauber.common.entity.VanillaFireballReplacement;
import industries.angelic.uraltezauber.common.item.ArtefactEventHandler;
import industries.angelic.uraltezauber.common.item.ConjuredItemEventHandler;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.item.WizardArmourEventHandler;
import industries.angelic.uraltezauber.common.metamorphosis.BuiltInMetamorphoses;
import industries.angelic.uraltezauber.common.minion.SummonedCreatureEventHandler;
import industries.angelic.uraltezauber.common.network.PacketPlayerSpellData;
import industries.angelic.uraltezauber.common.network.PacketSpellGlyphData;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.player.PlayerSpellEventHandler;
import industries.angelic.uraltezauber.common.recipe.ModRecipes;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.behavior.BuiltInSpellBehaviors;
import industries.angelic.uraltezauber.common.statue.FrozenEntityEventHandler;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.statue.MultipartEntitySupport;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;
import industries.angelic.uraltezauber.common.wand.WandUpgradeEventHandler;
import industries.angelic.uraltezauber.common.world.CrystalFlowerBonemealHandler;
import industries.angelic.uraltezauber.common.world.CrystalFlowerWorldGenerator;
import industries.angelic.uraltezauber.common.world.CrystalOreWorldGenerator;
import industries.angelic.uraltezauber.common.world.SpellBookLoot;
import industries.angelic.uraltezauber.common.world.WandLoot;
import industries.angelic.uraltezauber.compat.enhancedvisuals.EnhancedVisualsDamage;
import industries.angelic.uraltezauber.config.DebugConfig;
import industries.angelic.uraltezauber.config.GameplayConfig;
import industries.angelic.uraltezauber.config.WorldgenConfig;
import industries.angelic.uraltezauber.gametest.AmuletGameTests;
import industries.angelic.uraltezauber.gametest.CharmGameTests;
import industries.angelic.uraltezauber.gametest.DimDoorsGameTests;
import industries.angelic.uraltezauber.gametest.GameTestRunner;
import industries.angelic.uraltezauber.gametest.GameTests;
import industries.angelic.uraltezauber.gametest.OpenBlocksGameTests;
import industries.angelic.uraltezauber.gametest.RiftSpellGameTests;
import industries.angelic.uraltezauber.gametest.SpectralWarpDoorGameTests;

public class CommonProxy {

    public void handleTimeDilation(int dimension, long time, java.util.Map<Integer, Integer> intervals) {}

    public void handlePossessionState(int dimension, int player, int body) {}

    public void handlePossessionMotion(int dimension, int body, int sequence,
        industries.angelic.uraltezauber.common.spell.PossessionMovement.Snapshot snapshot) {}

    public void predictPossessionMovement(net.minecraft.entity.EntityLivingBase body) {}

    public void timeDilationParticle(net.minecraft.entity.Entity entity) {}

    public void dragonFireballTrail(industries.angelic.uraltezauber.common.entity.EntityDragonSpellFireball fireball) {}

    public void updateTotem(industries.angelic.uraltezauber.common.entity.EntitySpellTotem totem) {}

    public void shulkerTrail(industries.angelic.uraltezauber.common.entity.EntitySpellShulkerBullet bullet) {}

    public void updateStormcloud(industries.angelic.uraltezauber.common.entity.EntityStormcloud cloud) {}

    public void updateZombiePortal(industries.angelic.uraltezauber.common.entity.EntityZombiePortal portal) {}

    public void boulderParticles(industries.angelic.uraltezauber.common.entity.EntitySpellBoulder boulder, int count) {}

    public void updateParalysis(net.minecraft.entity.EntityLivingBase living) {}

    public void updateFrostStep(net.minecraft.entity.EntityLivingBase living) {}

    public void updateGrappleTether(industries.angelic.uraltezauber.common.entity.EntityGrappleTether tether) {}

    public void releaseGrappleTether(industries.angelic.uraltezauber.common.entity.EntityGrappleTether tether) {}

    public void handleChargeState(int entityId, int ticks, double speed) {}

    public void handleContainmentAnchor(int dimension, double x, double y, double z) {}

    public void handleArcaneLockState(int dimension, int x, int y, int z, boolean locked) {}

    public void handleArcaneLockPulse(int dimension, int x, int y, int z) {}

    public void handleArcaneLockTransition(int dimension, int x, int y, int z, boolean locked) {}

    public void handleMobileArcaneLock(int dimension, int entityId, UUID uuid, int action) {}

    public void spawnIceballTrail(industries.angelic.uraltezauber.common.entity.EntityIceball ball) {}

    // Old saves use integer properties. Give GTNHLib the decimal type before it applies
    // the new bounds, otherwise Forge tries to parse "1.0" as an integer in the editor.
    private static void migrateForcefieldRadii() {
        var config = ConfigurationManager.getConfig(GameplayConfig.class);
        if (!config.hasCategory("magic.forcefield")) return;
        var category = config.getCategory("magic.forcefield");
        for (String key : new String[] { "minRadius", "maxRadius" }) {
            Property old = category.get(key);
            if (old != null && old.getType() == Property.Type.INTEGER && !old.isList()) {
                category.put(key, new Property(key, old.getString(), Property.Type.DOUBLE));
            }
        }
    }

    public void preInit(FMLPreInitializationEvent event) {
        try {
            ConfigurationManager.registerConfig(GameplayConfig.class);
            ConfigurationManager.registerConfig(industries.angelic.uraltezauber.config.ArmourConfig.class);
            ConfigurationManager.registerConfig(WorldgenConfig.class);
            ConfigurationManager.registerConfig(DebugConfig.class);
            ConfigurationManager.registerConfig(industries.angelic.uraltezauber.config.MagicKnobsConfig.class);
            migrateForcefieldRadii();
            ConfigurationManager.registerConfig(industries.angelic.uraltezauber.config.MagicConfig.class);
            ConfigurationManager.registerConfig(industries.angelic.uraltezauber.config.MagicProgressionConfig.class);
        } catch (ConfigException exception) {
            throw new IllegalStateException("Unable to register Uralte Zauber configuration", exception);
        }
        BaubleExpandedSlots.tryAssignSlotsUpToMinimum(BaubleExpandedSlots.charmType, 1);
        BuiltInWandUpgrades.register();
        BuiltInMetamorphoses.register();
        ModPotions.register();
        ModEnchantments.register();
        industries.angelic.uraltezauber.common.wand.WandMaterial.prepare(event.getModConfigurationDirectory());
        ModItems.register();
        industries.angelic.uraltezauber.common.player.SpellDiscovery.registerAchievements();
        ModBlocks.register();
        ModRecipes.register();
        ModEntities.register();
        GameRegistry.registerWorldGenerator(CrystalOreWorldGenerator.INSTANCE, 0);
        GameRegistry.registerWorldGenerator(CrystalFlowerWorldGenerator.INSTANCE, 0);
        GameRegistry.registerWorldGenerator(new industries.angelic.uraltezauber.common.world.ManaWellGenerator(), 1);
        GameRegistry.registerWorldGenerator(new industries.angelic.uraltezauber.common.world.WizardTowerGenerator(), 2);
        industries.angelic.uraltezauber.common.world.VillageWizardTower.register();
        BuiltInSpellBehaviors.register();
        CompatManager.preInit();
        SpellDataManager.prepare(event.getModConfigurationDirectory());
        UralteZauber.LOG.info("I am {} at version {}", UralteZauber.MODNAME, Tags.VERSION);
    }

    public void init(FMLInitializationEvent event) {
        SpellDataManager.loadInitialSnapshot();
        SpellBookLoot.register();
        WandLoot.register();
        ContinuousSpellSessions.init();
        DispenserCasting.init();
        SpellCasting.behaviors()
            .freeze();
        WandUpgradeRegistry.freeze();
        MetamorphosisRegistry.freeze();
        UralteZauberNetwork.init();
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.spell.TimeDilation.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.spell.Possession.INSTANCE);
        industries.angelic.uraltezauber.common.spell.Possession.init();
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.spell.Possession.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.spell.Resurrection.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.spell.Resurrection.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.spell.TimeAcceleration.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.spell.TimeAcceleration.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.protection.ArcaneLocks.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ModPotions.containment);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.spell.ChargeMovement.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.spell.ChargeMovement.INSTANCE);
        CompatManager.init();
        MinecraftForge.EVENT_BUS.register(PlayerSpellEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.magic.MagicEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.magic.MagicForce.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FrostEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FearEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(MindTrickEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(MindControlEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(EnrageEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(OakfleshEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS
            .register(industries.angelic.uraltezauber.common.effect.UtilityMagicEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS
            .register(industries.angelic.uraltezauber.common.effect.DefensiveMagicEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FireskinEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(IceShroudEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(StaticAuraEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ShadowWardEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(DecayEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SoulbindingEffectHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(WandUpgradeEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(WizardArmourEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ArtefactEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.item.AmuletEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.item.AmuletCasting.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.item.AmuletResurrection.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.item.AmuletResurrection.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.item.AmuletCasting.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.item.CharmCasting.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.item.AmuletEffects.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(ArtefactEventHandler.INSTANCE);
        GameTests.register(AmuletGameTests.class);
        GameTests.register(CharmGameTests.class);
        GameTests.register(industries.angelic.uraltezauber.gametest.ConjuredItemGameTests.class);
        GameTests.register(industries.angelic.uraltezauber.gametest.MagicGameTests.class);
        GameTests.register(industries.angelic.uraltezauber.gametest.LecternGameTests.class);
        GameTests.register(industries.angelic.uraltezauber.gametest.CrowGameTests.class);
        GameTests.register(industries.angelic.uraltezauber.gametest.LootGameTests.class);
        GameTests.register(industries.angelic.uraltezauber.gametest.CrystalGameTests.class);
        GameTests.register(industries.angelic.uraltezauber.gametest.ManaWellGameTests.class);
        GameTests.register(industries.angelic.uraltezauber.gametest.WizardTowerGameTests.class);
        GameTests.register(industries.angelic.uraltezauber.gametest.WandGameTests.class);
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
            .register(industries.angelic.uraltezauber.common.entity.ForcefieldEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ConjuredItemEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ImbuementEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SummonedCreatureEventHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.common.magic.SustainedCasts.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.magic.SustainedCasts.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(PlayerSpellEventHandler.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.common.magic.MagicEventHandler.INSTANCE);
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

    public void postInit(FMLPostInitializationEvent event) {
        ModRecipes.registerRareParts();
        industries.angelic.uraltezauber.compat.roguelike.MageHall.register();
        if (EnhancedVisualsDamage.available()) EnhancedVisualsDamage.init();
    }

    public void wandFusionTick(industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench tile) {}

    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandCastSpell());
        event.registerServerCommand(new CommandDiscoverSpell());
        event.registerServerCommand(new CommandSpellBook());
        event.registerServerCommand(new CommandSpellScroll());
        event.registerServerCommand(new CommandWand());
        event.registerServerCommand(new industries.angelic.uraltezauber.common.command.CommandRunAs());
        event.registerServerCommand(new industries.angelic.uraltezauber.common.command.CommandMagic());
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

    public void playLecternBinding(TileEntityLectern lectern) {}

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

    public void spawnHomingSparkTrail(EntityHomingSpark spark) {}

    public void spawnHomingSparkImpact(EntityHomingSpark spark) {}

    public void spawnDartTrail(EntityDart dart) {}

    public void spawnDartDespawn(EntityDart dart, int hitSide) {}

    public void spawnMinionAmbientParticle(EntityZombieMinion minion) {}

    public void spawnDecoyTransition(net.minecraft.entity.EntityLivingBase decoy) {}

    public void playForcefieldAmbient(industries.angelic.uraltezauber.common.entity.EntityForcefield field) {}

    public void playTimeBubbleAmbient(industries.angelic.uraltezauber.common.entity.EntityTimeBubble bubble) {}

    public void spawnIceGiantParticles(net.minecraft.entity.EntityLivingBase giant, boolean transition) {}

    public void spawnGreaterWraithParticles(industries.angelic.uraltezauber.common.entity.EntityGreaterWraith wraith,
        boolean transition) {}

    public void spawnSpectralGolemParticles(net.minecraft.entity.EntityLivingBase golem, boolean transition) {}

    public void spawnHammerParticles(industries.angelic.uraltezauber.common.entity.EntityLightningHammer hammer) {}

    public void spawnEarthquakeParticles(industries.angelic.uraltezauber.common.entity.EntityEarthquake quake) {}

    public void spawnHealingAuraParticles(industries.angelic.uraltezauber.common.entity.EntityHealingAura aura) {}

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

    public void spawnFlamecatcherTrail(industries.angelic.uraltezauber.common.entity.EntityFlamecatcherArrow arrow) {}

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
        industries.angelic.uraltezauber.api.spell.SpellElement element) {}

    public void spawnImbuementEffect(industries.angelic.uraltezauber.common.tile.TileEntityImbuementAltar altar) {}

    public void handleSpellRayEffect(ResourceLocation effectId, Vec3 origin, Vec3 direction, double distance,
        int casterEntityId, int targetEntityId, float scale) {}

    public void handleSpellEntityEffect(ResourceLocation effectId, int entityId, double x, double y, double z,
        float scale) {}

    public void handleSpellAreaEffect(ResourceLocation effectId, double x, double y, double z, double radius) {}

    public void handleStatusMessage(String translationKey) {}

    public void handleCastCue(industries.angelic.uraltezauber.common.network.PacketCastCue.Cue cue) {}

    public void handleRiftCores() {}

    public void handleMagicStats(industries.angelic.uraltezauber.common.network.PacketMagicStats message) {}

    public void handleMagicPresence(industries.angelic.uraltezauber.common.network.PacketMagicPresence message) {}

    public void handleSustainedCasts(industries.angelic.uraltezauber.common.network.PacketSustainedCasts message) {}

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
