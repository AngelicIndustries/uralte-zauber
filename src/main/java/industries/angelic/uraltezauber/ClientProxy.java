package industries.angelic.uraltezauber;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.model.ModelSlime;
import net.minecraft.client.renderer.entity.RenderArrow;
import net.minecraft.client.renderer.entity.RenderCaveSpider;
import net.minecraft.client.renderer.entity.RenderFireball;
import net.minecraft.client.renderer.entity.RenderSlime;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.client.renderer.tileentity.RenderWitherSkull;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import industries.angelic.uraltezauber.client.ClientConnectionEvents;
import industries.angelic.uraltezauber.client.audio.ContinuousSpellSounds;
import industries.angelic.uraltezauber.client.audio.LecternBindingSound;
import industries.angelic.uraltezauber.client.audio.WandChargeEffects;
import industries.angelic.uraltezauber.client.command.CommandLightningWandTipCad;
import industries.angelic.uraltezauber.client.command.CommandWandHelix;
import industries.angelic.uraltezauber.client.entity.EntityHealBuffFX;
import industries.angelic.uraltezauber.client.entity.EntityLightningArcFX;
import industries.angelic.uraltezauber.client.gui.GuiSpellBook;
import industries.angelic.uraltezauber.client.gui.WandHud;
import industries.angelic.uraltezauber.client.input.WandControls;
import industries.angelic.uraltezauber.client.particle.BanishEffects;
import industries.angelic.uraltezauber.client.particle.BlinkEffects;
import industries.angelic.uraltezauber.client.particle.BlizzardEffects;
import industries.angelic.uraltezauber.client.particle.BuffSpellEffects;
import industries.angelic.uraltezauber.client.particle.ConjurationEffects;
import industries.angelic.uraltezauber.client.particle.CrystalFlowerEffects;
import industries.angelic.uraltezauber.client.particle.CureEffectsEffects;
import industries.angelic.uraltezauber.client.particle.DarknessOrbEffects;
import industries.angelic.uraltezauber.client.particle.DecayEffects;
import industries.angelic.uraltezauber.client.particle.DetonateEffects;
import industries.angelic.uraltezauber.client.particle.FireboltEffects;
import industries.angelic.uraltezauber.client.particle.FirebombEffects;
import industries.angelic.uraltezauber.client.particle.FlameRayEffects;
import industries.angelic.uraltezauber.client.particle.FlamingAxeEffects;
import industries.angelic.uraltezauber.client.particle.ForceArrowEffects;
import industries.angelic.uraltezauber.client.particle.ForceOrbEffects;
import industries.angelic.uraltezauber.client.particle.FrostAxeEffects;
import industries.angelic.uraltezauber.client.particle.FrostRayEffects;
import industries.angelic.uraltezauber.client.particle.GlideEffects;
import industries.angelic.uraltezauber.client.particle.HealEffects;
import industries.angelic.uraltezauber.client.particle.HomingSparkEffects;
import industries.angelic.uraltezauber.client.particle.IceChargeEffects;
import industries.angelic.uraltezauber.client.particle.IceLanceEffects;
import industries.angelic.uraltezauber.client.particle.IceShardEffects;
import industries.angelic.uraltezauber.client.particle.IceShroudEffects;
import industries.angelic.uraltezauber.client.particle.ImbueWeaponEffects;
import industries.angelic.uraltezauber.client.particle.IntimidateEffects;
import industries.angelic.uraltezauber.client.particle.InvigoratingPresenceEffects;
import industries.angelic.uraltezauber.client.particle.InvokeWeatherEffects;
import industries.angelic.uraltezauber.client.particle.LeapEffects;
import industries.angelic.uraltezauber.client.particle.LevitationEffects;
import industries.angelic.uraltezauber.client.particle.LightningArrowEffects;
import industries.angelic.uraltezauber.client.particle.LightningDiscEffects;
import industries.angelic.uraltezauber.client.particle.LightningPulseEffects;
import industries.angelic.uraltezauber.client.particle.LightningRayEffects;
import industries.angelic.uraltezauber.client.particle.LightningSigilEffects;
import industries.angelic.uraltezauber.client.particle.MagicMissileEffects;
import industries.angelic.uraltezauber.client.particle.MetamorphosisEffects;
import industries.angelic.uraltezauber.client.particle.MindControlEffects;
import industries.angelic.uraltezauber.client.particle.MindTrickEffects;
import industries.angelic.uraltezauber.client.particle.MinionEffects;
import industries.angelic.uraltezauber.client.particle.PocketFurnaceEffects;
import industries.angelic.uraltezauber.client.particle.PoisonBombEffects;
import industries.angelic.uraltezauber.client.particle.RaySpellEffects;
import industries.angelic.uraltezauber.client.particle.SmokeBombEffects;
import industries.angelic.uraltezauber.client.particle.SnareEffects;
import industries.angelic.uraltezauber.client.particle.SparkBombEffects;
import industries.angelic.uraltezauber.client.particle.StaticAuraEffects;
import industries.angelic.uraltezauber.client.particle.ThunderboltEffects;
import industries.angelic.uraltezauber.client.particle.TornadoEffects;
import industries.angelic.uraltezauber.client.particle.TransportationEffects;
import industries.angelic.uraltezauber.client.particle.TransportationStoneEffects;
import industries.angelic.uraltezauber.client.render.BanishBlinkEffect;
import industries.angelic.uraltezauber.client.render.ClairvoyancePathEffects;
import industries.angelic.uraltezauber.client.render.FirebombShockwaves;
import industries.angelic.uraltezauber.client.render.FrostScreenOverlay;
import industries.angelic.uraltezauber.client.render.LightningWandTipCad;
import industries.angelic.uraltezauber.client.render.LightningWandTipTuning;
import industries.angelic.uraltezauber.client.render.MagicLightHighlights;
import industries.angelic.uraltezauber.client.render.RenderBlank;
import industries.angelic.uraltezauber.client.render.RenderBlazeMinion;
import industries.angelic.uraltezauber.client.render.RenderBomb;
import industries.angelic.uraltezauber.client.render.RenderBubble;
import industries.angelic.uraltezauber.client.render.RenderDecay;
import industries.angelic.uraltezauber.client.render.RenderForceArrow;
import industries.angelic.uraltezauber.client.render.RenderFrozenNagaSegment;
import industries.angelic.uraltezauber.client.render.RenderHealBuff;
import industries.angelic.uraltezauber.client.render.RenderHomingSpark;
import industries.angelic.uraltezauber.client.render.RenderIceSpike;
import industries.angelic.uraltezauber.client.render.RenderIceWraith;
import industries.angelic.uraltezauber.client.render.RenderLightningArc;
import industries.angelic.uraltezauber.client.render.RenderLightningArrow;
import industries.angelic.uraltezauber.client.render.RenderLightningDisc;
import industries.angelic.uraltezauber.client.render.RenderLightningWraith;
import industries.angelic.uraltezauber.client.render.RenderMagicArrow;
import industries.angelic.uraltezauber.client.render.RenderMagicMissile;
import industries.angelic.uraltezauber.client.render.RenderMagicProjectile;
import industries.angelic.uraltezauber.client.render.RenderPocketFurnace;
import industries.angelic.uraltezauber.client.render.RenderPocketWorkbench;
import industries.angelic.uraltezauber.client.render.RenderRingOfFire;
import industries.angelic.uraltezauber.client.render.RenderSigil;
import industries.angelic.uraltezauber.client.render.RenderSkeletonMinion;
import industries.angelic.uraltezauber.client.render.RenderSnowGolemMinion;
import industries.angelic.uraltezauber.client.render.RenderSoftOrb;
import industries.angelic.uraltezauber.client.render.RenderSpiritHorse;
import industries.angelic.uraltezauber.client.render.RenderSpiritWolf;
import industries.angelic.uraltezauber.client.render.RenderZombieMinion;
import industries.angelic.uraltezauber.client.render.ShadowWardRenderHandler;
import industries.angelic.uraltezauber.client.render.ShieldRenderHandler;
import industries.angelic.uraltezauber.client.render.SixthSenseOverlay;
import industries.angelic.uraltezauber.client.render.SkinTextureCache;
import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;
import industries.angelic.uraltezauber.client.render.SpectralItemEffects;
import industries.angelic.uraltezauber.client.render.StatuePoseCache;
import industries.angelic.uraltezauber.client.render.TileEntityArcaneWorkbenchRenderer;
import industries.angelic.uraltezauber.client.render.TileEntityMagicLightRenderer;
import industries.angelic.uraltezauber.client.render.TransportationMarkers;
import industries.angelic.uraltezauber.client.render.WandCastingDiagnostics;
import industries.angelic.uraltezauber.client.render.WandCrystalMaskTexture;
import industries.angelic.uraltezauber.client.render.WandHelixPreview;
import industries.angelic.uraltezauber.client.render.WandHelixTuning;
import industries.angelic.uraltezauber.common.clairvoyance.ClairvoyancePath;
import industries.angelic.uraltezauber.common.entity.EntityBlazeMinion;
import industries.angelic.uraltezauber.common.entity.EntityBlazeMinionFireball;
import industries.angelic.uraltezauber.common.entity.EntityBlizzard;
import industries.angelic.uraltezauber.common.entity.EntityBubble;
import industries.angelic.uraltezauber.common.entity.EntityConjuredArrow;
import industries.angelic.uraltezauber.common.entity.EntityDarknessOrb;
import industries.angelic.uraltezauber.common.entity.EntityDart;
import industries.angelic.uraltezauber.common.entity.EntityDecay;
import industries.angelic.uraltezauber.common.entity.EntityFireSigil;
import industries.angelic.uraltezauber.common.entity.EntityFirebolt;
import industries.angelic.uraltezauber.common.entity.EntityFirebomb;
import industries.angelic.uraltezauber.common.entity.EntityForceArrow;
import industries.angelic.uraltezauber.common.entity.EntityForceOrb;
import industries.angelic.uraltezauber.common.entity.EntityFrostSigil;
import industries.angelic.uraltezauber.common.entity.EntityHomingSpark;
import industries.angelic.uraltezauber.common.entity.EntityIceCharge;
import industries.angelic.uraltezauber.common.entity.EntityIceLance;
import industries.angelic.uraltezauber.common.entity.EntityIceShard;
import industries.angelic.uraltezauber.common.entity.EntityIceSpike;
import industries.angelic.uraltezauber.common.entity.EntityIceWraith;
import industries.angelic.uraltezauber.common.entity.EntityLargeMagicFireball;
import industries.angelic.uraltezauber.common.entity.EntityLightningArrow;
import industries.angelic.uraltezauber.common.entity.EntityLightningDisc;
import industries.angelic.uraltezauber.common.entity.EntityLightningHammer;
import industries.angelic.uraltezauber.common.entity.EntityLightningSigil;
import industries.angelic.uraltezauber.common.entity.EntityLightningWraith;
import industries.angelic.uraltezauber.common.entity.EntityMagicFireball;
import industries.angelic.uraltezauber.common.entity.EntityMagicMissile;
import industries.angelic.uraltezauber.common.entity.EntityMagicSlime;
import industries.angelic.uraltezauber.common.entity.EntityPocketFurnace;
import industries.angelic.uraltezauber.common.entity.EntityPocketWorkbench;
import industries.angelic.uraltezauber.common.entity.EntityPoisonBomb;
import industries.angelic.uraltezauber.common.entity.EntityRingOfFire;
import industries.angelic.uraltezauber.common.entity.EntityShield;
import industries.angelic.uraltezauber.common.entity.EntitySkeletonMinion;
import industries.angelic.uraltezauber.common.entity.EntitySkeletonMinionArrow;
import industries.angelic.uraltezauber.common.entity.EntitySmokeBomb;
import industries.angelic.uraltezauber.common.entity.EntitySnowGolemMinion;
import industries.angelic.uraltezauber.common.entity.EntitySparkBomb;
import industries.angelic.uraltezauber.common.entity.EntitySpellSnowball;
import industries.angelic.uraltezauber.common.entity.EntitySpellWitherSkull;
import industries.angelic.uraltezauber.common.entity.EntitySpiderMinion;
import industries.angelic.uraltezauber.common.entity.EntitySpiritHorse;
import industries.angelic.uraltezauber.common.entity.EntitySpiritWolf;
import industries.angelic.uraltezauber.common.entity.EntityThunderbolt;
import industries.angelic.uraltezauber.common.entity.EntityTornado;
import industries.angelic.uraltezauber.common.entity.EntityZombieMinion;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.network.NetworkProtocol;
import industries.angelic.uraltezauber.common.network.PacketPlayerSpellData;
import industries.angelic.uraltezauber.common.network.PacketSpellGlyphData;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellEffectIds;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.statue.MultipartEntitySupport;
import industries.angelic.uraltezauber.common.statue.StatueRiders;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;
import industries.angelic.uraltezauber.common.tile.TileEntityMagicLight;
import industries.angelic.uraltezauber.common.world.SpellGlyphData;
import industries.angelic.uraltezauber.compat.dimdoors.DimDoorsRiftCores;
import industries.angelic.uraltezauber.compat.enhancedvisuals.EnhancedVisualsDamage;
import industries.angelic.uraltezauber.compat.enhancedvisuals.EnhancedVisualsMarks;
import industries.angelic.uraltezauber.config.ClientConfig;

@SuppressWarnings("unused")
public class ClientProxy extends CommonProxy {

    private final Map<Entity, UUID> mobileArcaneLockUuids = new WeakHashMap<>();

    @Override
    public void handlePossessionState(int dimension, int player, int body) {
        var mc = net.minecraft.client.Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            if (mc.theWorld != null && mc.theWorld.provider.dimensionId == dimension) {
                if (mc.thePlayer != null && mc.thePlayer.getEntityId() == player && body < 0)
                    industries.angelic.uraltezauber.client.particle.PossessionPrediction.reset();
                industries.angelic.uraltezauber.common.spell.Possession.receive(mc.theWorld, player, body);
            }
        });
    }

    @Override
    public void handlePossessionMotion(int dimension, int body, int sequence,
        industries.angelic.uraltezauber.common.spell.PossessionMovement.Snapshot snapshot) {
        var mc = Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            if (mc.theWorld == null || mc.theWorld.provider.dimensionId != dimension) return;
            var entity = industries.angelic.uraltezauber.common.spell.Possession.body(mc.thePlayer);
            if (entity != null && entity.getEntityId() == body)
                industries.angelic.uraltezauber.client.particle.PossessionPrediction
                    .receive(entity, sequence, snapshot);
        });
    }

    @Override
    public void handleTimeDilation(int dimension, long time, java.util.Map<Integer, Integer> intervals) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                var world = Minecraft.getMinecraft().theWorld;
                if (world != null && world.provider.dimensionId == dimension)
                    industries.angelic.uraltezauber.common.spell.TimeDilation.receive(world, time, intervals);
            });
    }

    @Override
    public void predictPossessionMovement(net.minecraft.entity.EntityLivingBase body) {
        industries.angelic.uraltezauber.client.particle.PossessionPrediction.travel(body);
    }

    @Override
    public void timeDilationParticle(net.minecraft.entity.Entity entity) {
        industries.angelic.uraltezauber.client.particle.TimeSpellEffects.dilation(entity);
    }

    @Override
    public void updateZombiePortal(industries.angelic.uraltezauber.common.entity.EntityZombiePortal portal) {
        industries.angelic.uraltezauber.client.particle.MasterConstructEffects.portal(portal);
    }

    @Override
    public void boulderParticles(industries.angelic.uraltezauber.common.entity.EntitySpellBoulder boulder, int count) {
        industries.angelic.uraltezauber.client.particle.MasterConstructEffects.boulder(boulder, count);
    }

    @Override
    public void updateStormcloud(industries.angelic.uraltezauber.common.entity.EntityStormcloud cloud) {
        industries.angelic.uraltezauber.client.particle.SmokeBombEffects.stormcloud(cloud);
    }

    @Override
    public void shulkerTrail(industries.angelic.uraltezauber.common.entity.EntitySpellShulkerBullet bullet) {
        industries.angelic.uraltezauber.client.particle.UtilitySpellEffects.shulkerTrail(bullet);
    }

    @Override
    public void updateTotem(industries.angelic.uraltezauber.common.entity.EntitySpellTotem totem) {
        industries.angelic.uraltezauber.client.particle.TotemEffects.update(totem);
    }

    @Override
    public void dragonFireballTrail(industries.angelic.uraltezauber.common.entity.EntityDragonSpellFireball fireball) {
        industries.angelic.uraltezauber.client.particle.UtilitySpellEffects.dragonTrail(fireball);
    }

    @Override
    public void updateParalysis(net.minecraft.entity.EntityLivingBase living) {
        industries.angelic.uraltezauber.client.particle.UtilitySpellEffects.paralysis(living);
    }

    @Override
    public void updateFrostStep(net.minecraft.entity.EntityLivingBase living) {
        industries.angelic.uraltezauber.client.particle.UtilitySpellEffects.frostStep(living);
    }

    @Override
    public void updateGrappleTether(industries.angelic.uraltezauber.common.entity.EntityGrappleTether tether) {
        if (Minecraft.getMinecraft().thePlayer != null) tether.predictBlockPull(Minecraft.getMinecraft().thePlayer);
    }

    @Override
    public void releaseGrappleTether(industries.angelic.uraltezauber.common.entity.EntityGrappleTether tether) {
        industries.angelic.uraltezauber.client.render.RenderGrappleTether.release(tether);
    }

    @Override
    public void handleContainmentAnchor(int dimension, double x, double y, double z) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                var player = Minecraft.getMinecraft().thePlayer;
                if (player != null && player.dimension == dimension)
                    industries.angelic.uraltezauber.common.effect.PotionContainment.setAnchor(player, x, y, z);
            });
    }

    @Override
    public void handleArcaneLockState(int dimension, int x, int y, int z, boolean locked) {
        var connection = Minecraft.getMinecraft()
            .getNetHandler();
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (connection == null || connection != Minecraft.getMinecraft()
                    .getNetHandler()) return;
                net.minecraft.client.multiplayer.WorldClient world = Minecraft.getMinecraft().theWorld;
                if (world != null && world.provider.dimensionId == dimension)
                    industries.angelic.uraltezauber.common.protection.ArcaneLocks
                        .receiveClientState(dimension, x, y, z, locked);
            });
    }

    @Override
    public void handleArcaneLockPulse(int dimension, int x, int y, int z) {
        var connection = Minecraft.getMinecraft()
            .getNetHandler();
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (connection == null || connection != Minecraft.getMinecraft()
                    .getNetHandler()) return;
                net.minecraft.client.multiplayer.WorldClient world = Minecraft.getMinecraft().theWorld;
                if (world != null && world.provider.dimensionId == dimension)
                    industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer.INSTANCE.pulse(world, x, y, z);
            });
    }

    @Override
    public void handleArcaneLockTransition(int dimension, int x, int y, int z, boolean locked) {
        var connection = Minecraft.getMinecraft()
            .getNetHandler();
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (connection == null || connection != Minecraft.getMinecraft()
                    .getNetHandler()) return;
                var world = Minecraft.getMinecraft().theWorld;
                if (world == null || world.provider.dimensionId != dimension) return;
                industries.angelic.uraltezauber.common.protection.ArcaneLocks
                    .receiveClientState(dimension, x, y, z, locked);
                industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer.INSTANCE
                    .transition(world, x, y, z, locked);
            });
    }

    @Override
    public void handleMobileArcaneLock(int dimension, int entityId, UUID uuid, int action) {
        var connection = Minecraft.getMinecraft()
            .getNetHandler();
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (connection == null || connection != Minecraft.getMinecraft()
                    .getNetHandler()) return;
                var world = Minecraft.getMinecraft().theWorld;
                if (world == null || world.provider.dimensionId != dimension) return;
                Entity entity = world.getEntityByID(entityId);
                if (entity == null || uuid == null
                    || !industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.supports(entity)) return;
                // Vanilla's 1.7 spawn packets do not transmit Entity#getUniqueID. The first state
                // snapshot establishes the connection-local entity/UUID pair; action packets must
                // continue to match it. Weak keys naturally disappear when an entity unloads.
                if (action == industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_STATE_LOCKED
                    || action
                        == industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_STATE_UNLOCKED)
                    mobileArcaneLockUuids.put(entity, uuid);
                else if (!uuid.equals(mobileArcaneLockUuids.get(entity))) return;
                industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.receiveClientAction(entity, action);
                if (action == industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_LOCK
                    || action == industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_UNLOCK)
                    industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer.INSTANCE.transition(
                        entity,
                        action == industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_LOCK);
                else if (action == industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_PULSE)
                    industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer.INSTANCE.pulse(entity);
                else if (action == industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_OPEN
                    || action == industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_CLOSE)
                    industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer.INSTANCE.pulse(entity);
            });
    }

    @Override
    public void handleChargeState(int entityId, int ticks, double speed) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                var world = Minecraft.getMinecraft().theWorld;
                if (world != null
                    && world.getEntityByID(entityId) instanceof net.minecraft.entity.player.EntityPlayer player)
                    industries.angelic.uraltezauber.common.spell.ChargeMovement.receive(player, ticks, speed);
            });
    }

    @Override
    public void spawnIceballTrail(industries.angelic.uraltezauber.common.entity.EntityIceball ball) {
        industries.angelic.uraltezauber.client.particle.UtilitySpellEffects.iceball(ball);
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        LightningWandTipTuning.init(event.getModConfigurationDirectory());
        WandHelixTuning.init(event.getModConfigurationDirectory());
        try {
            ConfigurationManager.registerConfig(ClientConfig.class);
        } catch (ConfigException exception) {
            throw new IllegalStateException("Unable to register Uralte Zauber client configuration", exception);
        }
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        ClientCommandHandler.instance.registerCommand(new CommandLightningWandTipCad());
        ClientCommandHandler.instance.registerCommand(new CommandWandHelix());
        hideConjuredItemsFromNei();
        WandControls.init();
        industries.angelic.uraltezauber.client.input.ChannelControls.init();
        industries.angelic.uraltezauber.client.gui.MagicHud.init();
        industries.angelic.uraltezauber.client.gui.ChannelIndicator.init();
        industries.angelic.uraltezauber.client.gui.HudSlots.init();
        industries.angelic.uraltezauber.client.gui.WandStrain.init();
        industries.angelic.uraltezauber.client.gui.MagicDebugOverlay.init();
        industries.angelic.uraltezauber.client.render.ChannelWorldOverlay.init();
        industries.angelic.uraltezauber.client.render.DispelPreview.init();
        industries.angelic.uraltezauber.client.render.GreyTextures.init();
        industries.angelic.uraltezauber.client.render.FontOfManaRings.init();
        if (Loader.isModLoaded("pastfootsteps"))
            industries.angelic.uraltezauber.compat.pastfootsteps.PastFootstepsMuffle.init();
        WandHud.init();
        ContinuousSpellSounds.init();
        industries.angelic.uraltezauber.client.audio.TimeBubbleSounds.init();
        GlideEffects.init();
        LevitationEffects.init();
        WandChargeEffects.init();
        WandCastingDiagnostics.init();
        WandCrystalMaskTexture.init();
        SkinTextureCache.init();
        industries.angelic.uraltezauber.client.render.SpellColours.init();
        if (EnhancedVisualsDamage.available()) EnhancedVisualsMarks.init();
        LightningWandTipCad.init();
        SpectralItemEffects.init();
        industries.angelic.uraltezauber.client.particle.LightArmourTrailEffects.init();
        WandHelixPreview.init();
        TransportationMarkers.init();
        MagicLightHighlights.init();
        FirebombShockwaves.init();
        BanishBlinkEffect.init();
        industries.angelic.uraltezauber.client.render.HammerImpactShake.init();
        SixthSenseOverlay.init();
        industries.angelic.uraltezauber.client.particle.TimeSpellEffects.init();
        industries.angelic.uraltezauber.client.particle.PossessionEffects.init();
        ClairvoyancePathEffects.init();
        ShieldRenderHandler.init();
        ShadowWardRenderHandler.init();
        FMLCommonHandler.instance()
            .bus()
            .register(ClientConnectionEvents.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.client.render.WandSprites.INSTANCE);
        MinecraftForge.EVENT_BUS.register(MagicMissileEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FlameRayEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FrostRayEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(IceShardEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SmokeBombEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SnareEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(TransportationStoneEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(LightningPulseEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FrostScreenOverlay.INSTANCE);
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityWizard.class,
            new industries.angelic.uraltezauber.client.render.RenderWizard());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityJournalCrow.class,
            new industries.angelic.uraltezauber.client.render.RenderJournalCrow());
        RenderingRegistry.registerEntityRenderingHandler(EntityMagicMissile.class, new RenderMagicMissile());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityLevitatingSpellBlock.class,
            new industries.angelic.uraltezauber.client.render.RenderLevitatingSpellBlock());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityDragonSpellFireball.class,
            new industries.angelic.uraltezauber.client.render.RenderDragonSpellFireball());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityDragonBreathCloud.class,
            new industries.angelic.uraltezauber.client.render.RenderDragonBreathCloud());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntitySpellFangs.class,
            new industries.angelic.uraltezauber.client.render.RenderSpellFangs());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntitySpellTotem.class,
            new industries.angelic.uraltezauber.client.render.RenderSpellTotem());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntitySpellShulkerBullet.class,
            new industries.angelic.uraltezauber.client.render.RenderSpellShulkerBullet());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityStormcloud.class,
            new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityEmber.class,
            new industries.angelic.uraltezauber.client.render.RenderEmber());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityCombustionRune.class,
            new industries.angelic.uraltezauber.client.render.RenderSigil(
                new ResourceLocation("uraltezauber:textures/entity/combustion_rune.png"),
                .2F));
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityGrappleTether.class,
            new industries.angelic.uraltezauber.client.render.RenderGrappleTether());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityIceBarrier.class,
            new industries.angelic.uraltezauber.client.render.RenderIceBarrier());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityIceball.class,
            new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityVexMinion.class,
            new industries.angelic.uraltezauber.client.render.RenderVexMinion());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityStormElemental.class,
            new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityShadowWraith.class,
            new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntitySilverfishMinion.class,
            new industries.angelic.uraltezauber.client.render.RenderMasterMinion(
                new net.minecraft.client.model.ModelSilverfish(),
                new ResourceLocation("minecraft:textures/entity/silverfish.png"),
                0.3F));
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntitySpectralGolem.class,
            new industries.angelic.uraltezauber.client.render.RenderMasterMinion(
                new industries.angelic.uraltezauber.client.render.ModelSpectralGolem(),
                "spectral_golem",
                0.7F));
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityLightningHammer.class,
            new industries.angelic.uraltezauber.client.render.RenderLightningHammer());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityEarthquake.class,
            new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityBlackHole.class,
            new industries.angelic.uraltezauber.client.render.RenderBlackHole());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityArrowRain.class,
            new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityRainArrow.class,
            new RenderArrow());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityHealingAura.class,
            new industries.angelic.uraltezauber.client.render.RenderTimedArea());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityForcefield.class,
            new industries.angelic.uraltezauber.client.render.RenderTimedArea());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityTimeBubble.class,
            new industries.angelic.uraltezauber.client.render.RenderTimedArea());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityHailstorm.class,
            new industries.angelic.uraltezauber.client.render.RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityMeteor.class,
            new industries.angelic.uraltezauber.client.render.RenderMeteor());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityDecoy.class,
            new industries.angelic.uraltezauber.client.render.RenderDecoy());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityPhoenix.class,
            new industries.angelic.uraltezauber.client.render.RenderMasterMinion(
                new industries.angelic.uraltezauber.client.render.ModelPhoenix(),
                "phoenix",
                0.5F));
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityIceGiant.class,
            new industries.angelic.uraltezauber.client.render.RenderMasterMinion(
                new industries.angelic.uraltezauber.client.render.ModelIceGiant(),
                "ice_giant",
                0.7F));
        ResourceLocation fireballTexture = new ResourceLocation(
            UralteZauber.MODID,
            "textures/entity/magic_fireball.png");
        RenderingRegistry.registerEntityRenderingHandler(
            EntityMagicFireball.class,
            new RenderMagicProjectile(0.7F, fireballTexture));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityLargeMagicFireball.class,
            new RenderMagicProjectile(1.5F, fireballTexture));
        RenderingRegistry.registerEntityRenderingHandler(
            EntitySmokeBomb.class,
            new RenderBomb(new ResourceLocation(UralteZauber.MODID, "textures/items/smoke_bomb.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityFirebomb.class,
            new RenderBomb(new ResourceLocation(UralteZauber.MODID, "textures/items/firebomb.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityPoisonBomb.class,
            new RenderBomb(new ResourceLocation(UralteZauber.MODID, "textures/items/poison_bomb.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityIceCharge.class,
            new RenderBomb(new ResourceLocation(UralteZauber.MODID, "textures/entity/ice_charge.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(
            EntitySparkBomb.class,
            new RenderBomb(new ResourceLocation(UralteZauber.MODID, "textures/items/spark_bomb.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(EntityHomingSpark.class, new RenderHomingSpark());
        RenderingRegistry.registerEntityRenderingHandler(
            EntityFireSigil.class,
            new RenderSigil(new ResourceLocation(UralteZauber.MODID, "textures/entity/fire_sigil.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityFrostSigil.class,
            new RenderSigil(new ResourceLocation(UralteZauber.MODID, "textures/entity/frost_sigil.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityLightningSigil.class,
            new RenderSigil(new ResourceLocation(UralteZauber.MODID, "textures/entity/lightning_sigil.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(EntityPocketFurnace.class, new RenderPocketFurnace());
        RenderingRegistry.registerEntityRenderingHandler(EntityPocketWorkbench.class, new RenderPocketWorkbench());
        RenderingRegistry.registerEntityRenderingHandler(EntityShield.class, new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            EntityFirebolt.class,
            new RenderMagicProjectile(0.2F, new ResourceLocation(UralteZauber.MODID, "textures/entity/firebolt.png")));
        RenderSoftOrb softOrbRenderer = new RenderSoftOrb();
        MinecraftForge.EVENT_BUS.register(SoftProjectileRenderPass.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.client.render.MirageDisplacement.INSTANCE);
        MinecraftForge.EVENT_BUS
            .register(industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer.INSTANCE);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer.INSTANCE);
        MinecraftForge.EVENT_BUS.register(industries.angelic.uraltezauber.client.particle.ChannelBeamEffects.INSTANCE);
        MinecraftForge.EVENT_BUS
            .register(industries.angelic.uraltezauber.client.render.RenderContainmentField.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(SoftProjectileRenderPass.INSTANCE);
        RenderingRegistry.registerEntityRenderingHandler(EntityForceOrb.class, softOrbRenderer);
        RenderingRegistry.registerEntityRenderingHandler(EntityDarknessOrb.class, softOrbRenderer);
        RenderingRegistry.registerEntityRenderingHandler(EntitySpellSnowball.class, new RenderSnowball(Items.snowball));
        RenderingRegistry.registerEntityRenderingHandler(EntityThunderbolt.class, new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            EntityDart.class,
            new RenderMagicArrow(
                new ResourceLocation(UralteZauber.MODID, "textures/entity/dart.png"),
                8,
                2,
                16,
                5,
                true));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityIceShard.class,
            new RenderMagicArrow(
                new ResourceLocation(UralteZauber.MODID, "textures/entity/ice_shard.png"),
                8,
                2,
                16,
                5,
                false));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityIceLance.class,
            new RenderMagicArrow(
                new ResourceLocation(UralteZauber.MODID, "textures/entity/ice_lance.png"),
                16,
                3,
                22,
                5,
                false));
        RenderingRegistry.registerEntityRenderingHandler(EntityLightningArrow.class, new RenderLightningArrow());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityZombiePortal.class,
            new industries.angelic.uraltezauber.client.render.RenderZombiePortal());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntitySpellBoulder.class,
            new industries.angelic.uraltezauber.client.render.RenderSpellBoulder());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityFlamecatcherArrow.class,
            new RenderMagicArrow(
                new ResourceLocation(UralteZauber.MODID, "textures/entity/flamecatcher_arrow.png"),
                8,
                2,
                16,
                5,
                true));
        RenderingRegistry.registerEntityRenderingHandler(EntityZombieMinion.class, new RenderZombieMinion());
        RenderingRegistry.registerEntityRenderingHandler(EntitySkeletonMinion.class, new RenderSkeletonMinion());
        RenderingRegistry.registerEntityRenderingHandler(EntitySkeletonMinionArrow.class, new RenderArrow());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityPossessionArrow.class,
            new RenderArrow());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.uraltezauber.common.entity.EntityPossessionPotion.class,
            new net.minecraft.client.renderer.entity.RenderSnowball(net.minecraft.init.Items.potionitem, 16388));
        RenderingRegistry.registerEntityRenderingHandler(EntityConjuredArrow.class, new RenderArrow());
        RenderingRegistry.registerEntityRenderingHandler(EntityForceArrow.class, new RenderForceArrow());
        RenderingRegistry.registerEntityRenderingHandler(EntitySnowGolemMinion.class, new RenderSnowGolemMinion());
        RenderingRegistry.registerEntityRenderingHandler(EntitySpiritWolf.class, new RenderSpiritWolf());
        RenderingRegistry.registerEntityRenderingHandler(EntitySpiritHorse.class, new RenderSpiritHorse());
        RenderingRegistry.registerEntityRenderingHandler(EntitySpiderMinion.class, new RenderCaveSpider());
        RenderingRegistry.registerEntityRenderingHandler(
            EntityMagicSlime.class,
            new RenderSlime(new ModelSlime(16), new ModelSlime(0), 0.25F));
        RenderingRegistry.registerEntityRenderingHandler(EntityBlazeMinion.class, new RenderBlazeMinion());
        RenderingRegistry.registerEntityRenderingHandler(EntityBlazeMinionFireball.class, new RenderFireball(0.5F));
        RenderingRegistry.registerEntityRenderingHandler(EntityRingOfFire.class, new RenderRingOfFire());
        RenderingRegistry.registerEntityRenderingHandler(EntityDecay.class, new RenderDecay());
        RenderingRegistry.registerEntityRenderingHandler(EntityBlizzard.class, new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            EntityTornado.class,
            new industries.angelic.uraltezauber.client.render.RenderTornado());
        RenderingRegistry.registerEntityRenderingHandler(EntityIceWraith.class, new RenderIceWraith());
        RenderingRegistry.registerEntityRenderingHandler(EntityLightningWraith.class, new RenderLightningWraith());
        RenderingRegistry.registerEntityRenderingHandler(EntityLightningDisc.class, new RenderLightningDisc());
        RenderingRegistry.registerEntityRenderingHandler(EntityIceSpike.class, new RenderIceSpike());
        RenderingRegistry.registerEntityRenderingHandler(EntityBubble.class, new RenderBubble());
        RenderingRegistry.registerEntityRenderingHandler(EntitySpellWitherSkull.class, new RenderWitherSkull());
        RenderingRegistry.registerEntityRenderingHandler(EntityLightningArcFX.class, new RenderLightningArc());
        RenderingRegistry.registerEntityRenderingHandler(EntityHealBuffFX.class, new RenderHealBuff());
        ClientRegistry
            .bindTileEntitySpecialRenderer(TileEntityArcaneWorkbench.class, new TileEntityArcaneWorkbenchRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityMagicLight.class, new TileEntityMagicLightRenderer());
        industries.angelic.uraltezauber.client.render.LecternRenderer.register();
        industries.angelic.uraltezauber.client.render.RawCrystalRenderer.register();
        industries.angelic.uraltezauber.client.render.ManaWellRenderer.register();
        var ritualRenderer = new industries.angelic.uraltezauber.client.render.TileEntityRitualRenderer();
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            industries.angelic.uraltezauber.common.item.ModItems.LIGHTNING_HAMMER,
            new industries.angelic.uraltezauber.client.render.RenderItemLightningHammer());
        industries.angelic.uraltezauber.client.gui.AmuletResurrectionGui.init();
        ClientRegistry.bindTileEntitySpecialRenderer(
            industries.angelic.uraltezauber.common.tile.TileEntityImbuementAltar.class,
            ritualRenderer);
        ClientRegistry.bindTileEntitySpecialRenderer(
            industries.angelic.uraltezauber.common.tile.TileEntityReceptacle.class,
            ritualRenderer);
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            net.minecraft.item.Item.getItemFromBlock(industries.angelic.uraltezauber.common.block.ModBlocks.RECEPTACLE),
            ritualRenderer);
        ((net.minecraft.client.resources.IReloadableResourceManager) net.minecraft.client.Minecraft.getMinecraft()
            .getResourceManager())
                .registerReloadListener(industries.angelic.uraltezauber.client.render.CuboidModel.RECEPTACLE);
        ((net.minecraft.client.resources.IReloadableResourceManager) net.minecraft.client.Minecraft.getMinecraft()
            .getResourceManager())
                .registerReloadListener(industries.angelic.uraltezauber.client.render.CuboidModel.WALL);
    }

    @Override
    public void wandFusionTick(industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench tile) {
        industries.angelic.uraltezauber.client.audio.WandFusionSound.play(tile);
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);
        if (industries.angelic.uraltezauber.compat.roguelike.MageHall.enabled) {
            MinecraftForge.EVENT_BUS.register(new industries.angelic.uraltezauber.compat.roguelike.TrialRenderer());
        }
        if (Loader.isModLoaded("TwilightForest")) {
            RenderFrozenNagaSegment.register();
        }
    }

    @Override
    public void spawnCrystalFlowerSparkle(World world, double x, double y, double z, float red, float green, float blue,
        int lifetime) {
        CrystalFlowerEffects.spawn(world, x, y, z, red, green, blue, lifetime);
    }

    @Override
    public void spawnTransportationCirclePreview(World world, int centreX, int y, int centreZ) {
        TransportationStoneEffects.INSTANCE.spawnCirclePreview(world, centreX, y, centreZ);
    }

    @Override
    public void spawnReceptacleParticles(World world, double x, double y, double z,
        industries.angelic.uraltezauber.api.spell.SpellElement element) {
        industries.angelic.uraltezauber.client.particle.ImbuementEffects.receptacle(world, x, y, z, element);
    }

    @Override
    public void spawnImbuementEffect(industries.angelic.uraltezauber.common.tile.TileEntityImbuementAltar altar) {
        industries.angelic.uraltezauber.client.particle.ImbuementEffects.start(altar);
        // A saved/in-progress ritual may be newly tracked: don't restart the whole casting clip halfway through.
        if (altar.getProgress(0) <= 3F / industries.angelic.uraltezauber.common.tile.TileEntityImbuementAltar.DURATION)
            Minecraft.getMinecraft()
                .getSoundHandler()
                .playSound(new industries.angelic.uraltezauber.client.audio.ImbuementSound(altar));
    }

    @Override
    public void handleServerHello(int protocolVersion, String spellDataHash) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                String clientHash = SpellDataManager.current()
                    .getHash();
                String rejection = NetworkProtocol.rejectionReason(protocolVersion, spellDataHash, clientHash);
                if (rejection != null) {
                    UralteZauber.LOG.error(rejection);
                }
                UralteZauberNetwork.sendClientHello(clientHash);
            });
    }

    @Override
    public void handlePlayerSpellData(PacketPlayerSpellData message) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (message.getProtocolVersion() != NetworkProtocol.VERSION) {
                    UralteZauber.LOG
                        .error("Ignoring player spell data for incompatible protocol {}", message.getProtocolVersion());
                    return;
                }
                EntityPlayer player = Minecraft.getMinecraft().thePlayer;
                if (player != null) {
                    PlayerSpellData data = PlayerSpellData.getOrCreate(player);
                    boolean wasAwakened = data.isAwakened();
                    data.readSyncData(message.getData(), SpellDataManager.current());
                    if (message.getData()
                        .getBoolean("awakeningCue")) {
                        industries.angelic.uraltezauber.client.gui.MagicHud.awaken(player);
                    } else if (wasAwakened && !data.isAwakened()) {
                        industries.angelic.uraltezauber.client.gui.MagicHud.resetAwakening();
                    }
                }
            });
    }

    @Override
    public void handleSpellGlyphData(PacketSpellGlyphData message) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> SpellGlyphData.applyClientSync(message.getData()));
    }

    @Override
    public void openSpellBook(ItemStack stack) {
        Minecraft.getMinecraft()
            .displayGuiScreen(new GuiSpellBook(stack.copy()));
    }

    @Override
    public EntityPlayer getClientPlayer() {
        return Minecraft.getMinecraft().thePlayer;
    }

    @Override
    public void playLecternBinding(TileEntityLectern lectern) {
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(new LecternBindingSound(lectern));
    }

    @Override
    public void playWorkbenchFeedback(float pitch) {
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(
                PositionedSoundRecord.func_147674_a(
                    new ResourceLocation(UralteZauber.MODID, "block.arcane_workbench.bind_spell"),
                    pitch));
    }

    @Override
    public void spawnMagicMissileTrail(EntityMagicMissile missile) {
        MagicMissileEffects.spawnTrail(missile);
    }

    @Override
    public void spawnMagicMissileImpact(EntityMagicMissile missile, net.minecraft.util.MovingObjectPosition impact) {
        MagicMissileEffects.spawnImpact(missile, impact);
    }

    @Override
    public void spawnMagicFireballTrail(EntityMagicFireball fireball) {
        FlameRayEffects.spawnFireballTrail(fireball);
    }

    @Override
    public void spawnMagicFireballFluidReaction(EntityMagicFireball fireball) {
        FlameRayEffects.spawnFireballFluidReaction(fireball);
    }

    @Override
    public void spawnFireboltTrail(EntityFirebolt firebolt) {
        FireboltEffects.spawnTrail(firebolt);
    }

    @Override
    public void spawnFireboltImpact(EntityFirebolt firebolt) {
        FireboltEffects.spawnImpact(firebolt);
    }

    @Override
    public void spawnPocketFurnaceAmbient(EntityPocketFurnace furnace) {
        PocketFurnaceEffects.spawnAmbient(furnace);
    }

    @Override
    public void spawnPocketFurnaceCompletion(EntityPocketFurnace furnace) {
        PocketFurnaceEffects.spawnCompletion(furnace);
    }

    @Override
    public void spawnThunderboltTrail(EntityThunderbolt thunderbolt) {
        ThunderboltEffects.spawnTrail(thunderbolt);
    }

    @Override
    public void spawnThunderboltImpact(EntityThunderbolt thunderbolt) {
        ThunderboltEffects.spawnImpact(thunderbolt);
    }

    @Override
    public void spawnHomingSparkTrail(EntityHomingSpark spark) {
        HomingSparkEffects.spawnTrail(spark);
    }

    @Override
    public void spawnHomingSparkImpact(EntityHomingSpark spark) {
        HomingSparkEffects.spawnImpact(spark);
    }

    @Override
    public void spawnDartTrail(EntityDart dart) {
        double x = dart.posX + (dart.worldObj.rand.nextDouble() - 0.5) * dart.width;
        double y = dart.posY + dart.worldObj.rand.nextDouble() * dart.height;
        double z = dart.posZ + (dart.worldObj.rand.nextDouble() - 0.5) * dart.width;
        SnareEffects.spawnDartLeaf(x, y, z, 10 + dart.worldObj.rand.nextInt(5));
    }

    @Override
    public void spawnDartDespawn(EntityDart dart, int hitSide) {
        SnareEffects.spawnDartDespawn(dart.posX, dart.posY, dart.posZ, hitSide);
    }

    @Override
    public void spawnMinionAmbientParticle(EntityZombieMinion minion) {
        MinionEffects.spawnAmbient(minion);
    }

    @Override
    public void spawnSkeletonMinionAmbientParticle(EntitySkeletonMinion minion) {
        MinionEffects.spawnAmbient(minion);
    }

    @Override
    public void spawnSnowGolemAmbientParticle(EntitySnowGolemMinion minion) {
        MinionEffects.spawnSnowAmbient(minion);
    }

    @Override
    public void spawnSnowGolemTransitionParticle(EntitySnowGolemMinion minion) {
        MinionEffects.spawnSnowTransitionParticle(minion);
    }

    @Override
    public void spawnSnowGolemTransition(EntitySnowGolemMinion minion, boolean arrival) {
        MinionEffects.spawnSnowTransition(minion, arrival);
    }

    @Override
    public void spawnSpiritWolfAppearance(EntitySpiritWolf wolf) {
        MinionEffects.spawnSpiritWolfAppearance(wolf);
    }

    @Override
    public void spawnSpiritWolfAmbientParticle(EntitySpiritWolf wolf) {
        MinionEffects.spawnSpiritWolfAmbient(wolf);
    }

    @Override
    public void spawnSpiritHorseAppearance(EntitySpiritHorse horse) {
        MinionEffects.spawnSpiritHorseAppearance(horse);
    }

    @Override
    public void spawnSpiritHorseAmbientParticle(EntitySpiritHorse horse) {
        MinionEffects.spawnSpiritHorseAmbient(horse);
    }

    @Override
    public void spawnSpiderMinionTransition(EntitySpiderMinion minion) {
        MinionEffects.spawnSpiderTransition(minion);
    }

    @Override
    public void spawnSpiderMinionAmbientParticle(EntitySpiderMinion minion) {
        MinionEffects.spawnSpiderAmbient(minion);
    }

    @Override
    public void spawnFrostSigilAmbientParticle(EntityFrostSigil sigil) {
        FrostRayEffects.spawnSigilAmbient(sigil);
    }

    @Override
    public void spawnLightningSigilAmbientParticle(EntityLightningSigil sigil) {
        LightningSigilEffects.spawnAmbient(sigil);
    }

    @Override
    public void spawnLightningArrowTrail(EntityLightningArrow arrow) {
        LightningArrowEffects.spawnTrail(arrow);
    }

    @Override
    public void spawnFlamecatcherTrail(industries.angelic.uraltezauber.common.entity.EntityFlamecatcherArrow arrow) {
        industries.angelic.uraltezauber.client.particle.FlamecatcherEffects.trail(arrow);
    }

    @Override
    public void spawnLightningDiscTrail(EntityLightningDisc disc) {
        LightningDiscEffects.spawnTrail(disc);
    }

    @Override
    public void spawnDarknessOrbTrail(EntityDarknessOrb orb) {
        DarknessOrbEffects.spawnTrail(orb);
    }

    @Override
    public void spawnDecayAmbientParticle(EntityDecay decay) {
        DecayEffects.spawnAmbient(decay);
    }

    @Override
    public void spawnBlizzardParticles(EntityBlizzard blizzard) {
        BlizzardEffects.spawn(blizzard);
    }

    @Override
    public void spawnTornadoParticles(EntityTornado tornado) {
        TornadoEffects.spawn(tornado);
    }

    @Override
    public void spawnDecoyTransition(net.minecraft.entity.EntityLivingBase decoy) {
        industries.angelic.uraltezauber.client.particle.MasterSpellEffects.burst(decoy, 20, 0.7F, 0.35F, 1);
    }

    @Override
    public void playForcefieldAmbient(industries.angelic.uraltezauber.common.entity.EntityForcefield field) {
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(new industries.angelic.uraltezauber.client.audio.ForcefieldSound(field));
    }

    @Override
    public void playTimeBubbleAmbient(industries.angelic.uraltezauber.common.entity.EntityTimeBubble bubble) {
        industries.angelic.uraltezauber.client.audio.TimeBubbleSounds.play(bubble);
    }

    @Override
    public void spawnGreaterWraithParticles(industries.angelic.uraltezauber.common.entity.EntityGreaterWraith wraith,
        boolean transition) {
        industries.angelic.uraltezauber.client.particle.MasterSpellEffects.wraith(wraith, transition);
    }

    @Override
    public void spawnHammerParticles(industries.angelic.uraltezauber.common.entity.EntityLightningHammer hammer) {
        industries.angelic.uraltezauber.client.particle.MasterSpellEffects.hammer(hammer);
    }

    @Override
    public void spawnEarthquakeParticles(industries.angelic.uraltezauber.common.entity.EntityEarthquake quake) {
        industries.angelic.uraltezauber.client.particle.MasterSpellEffects.quake(quake);
    }

    @Override
    public void spawnSpectralGolemParticles(net.minecraft.entity.EntityLivingBase golem, boolean transition) {
        // The Light Golem's sparkles, in the gold of Lys; a burst of them as it comes and goes
        industries.angelic.uraltezauber.client.particle.MasterSpellEffects
            .burst(golem, transition ? 20 : 1, 1, 0.9F, 0.45F);
    }

    @Override
    public void spawnIceGiantParticles(net.minecraft.entity.EntityLivingBase giant, boolean transition) {
        industries.angelic.uraltezauber.client.particle.MasterSpellEffects.giant(giant, transition);
    }

    @Override
    public void spawnHealingAuraParticles(industries.angelic.uraltezauber.common.entity.EntityHealingAura aura) {
        industries.angelic.uraltezauber.client.particle.MasterSpellEffects.aura(aura);
    }

    @Override
    public void spawnIceWraithAmbientParticles(EntityIceWraith wraith) {
        MinionEffects.spawnIceWraithAmbient(wraith);
    }

    @Override
    public void spawnIceWraithTransition(EntityIceWraith wraith) {
        MinionEffects.spawnIceWraithTransition(wraith);
    }

    @Override
    public void spawnLightningWraithAmbientParticles(EntityLightningWraith wraith) {
        MinionEffects.spawnLightningWraithAmbient(wraith);
    }

    @Override
    public void spawnLightningWraithTransition(EntityLightningWraith wraith) {
        MinionEffects.spawnLightningWraithTransition(wraith);
    }

    @Override
    public void spawnIceShroudAmbient(EntityLivingBase entity) {
        IceShroudEffects.spawnAmbient(entity);
    }

    @Override
    public void spawnStaticAuraAmbient(EntityLivingBase entity) {
        StaticAuraEffects.spawnAmbient(entity);
    }

    @Override
    public void handleSpellRayEffect(ResourceLocation effectId, Vec3 origin, Vec3 direction, double distance,
        int casterEntityId, int targetEntityId, float scale) {
        Minecraft.getMinecraft()
            .func_152344_a(
                () -> {
                    RaySpellEffects.spawn(effectId, origin, direction, distance, casterEntityId, targetEntityId, scale);
                });
    }

    @Override
    public void handleSpellEntityEffect(ResourceLocation effectId, int entityId, double x, double y, double z,
        float scale) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (Minecraft.getMinecraft().theWorld == null) {
                    return;
                }
                if (industries.angelic.uraltezauber.common.magic.CrystalTap.EFFECT.equals(effectId)) {
                    CrystalFlowerEffects.draw(entityId, x, y, z);
                    return;
                }
                if (SpellIds.DISINTEGRATION.equals(effectId)) {
                    Entity target = Minecraft.getMinecraft().theWorld.getEntityByID(entityId);
                    if (target instanceof net.minecraft.entity.EntityLivingBase living)
                        industries.angelic.uraltezauber.client.render.DisintegrationVisual.begin(living);
                    return;
                }
                if (industries.angelic.uraltezauber.common.spell.SpellEffectIds.PURIFIED.equals(effectId)) {
                    Entity target = Minecraft.getMinecraft().theWorld.getEntityByID(entityId);
                    if (target instanceof net.minecraft.entity.EntityLivingBase living)
                        industries.angelic.uraltezauber.client.render.DisintegrationVisual.begin(living, true);
                    return;
                }
                if (industries.angelic.uraltezauber.common.spell.SpellEffectIds.STATUE_SHATTERED.equals(effectId)) {
                    Entity target = Minecraft.getMinecraft().theWorld.getEntityByID(entityId);
                    if (target instanceof net.minecraft.entity.EntityLivingBase living)
                        industries.angelic.uraltezauber.client.render.StatueShatterVisual.begin(living);
                    return;
                }
                if (SpellIds.ICE_SHARD.equals(effectId)) {
                    IceShardEffects.spawnImpact(Minecraft.getMinecraft().theWorld, x, y, z);
                    return;
                }
                if (SpellIds.ICE_LANCE.equals(effectId)) {
                    IceLanceEffects.spawnImpact(Minecraft.getMinecraft().theWorld, x, y, z);
                    return;
                }
                if (SpellIds.LIGHTNING_ARROW.equals(effectId)) {
                    LightningArrowEffects.spawnImpact(Minecraft.getMinecraft().theWorld, x, y, z);
                    return;
                }
                if (SpellIds.FORCE_ARROW.equals(effectId)) {
                    ForceArrowEffects.spawnImpact(Minecraft.getMinecraft().theWorld, x, y, z);
                    return;
                }
                if (SpellIds.ICE_STATUE.equals(effectId)) {
                    Entity entity = Minecraft.getMinecraft().theWorld.getEntityByID(entityId);
                    java.util.List<Entity> anchors = new java.util.ArrayList<>();
                    if (entity != null) {
                        anchors.add(entity);
                    }
                    if (entity instanceof net.minecraft.entity.EntityLivingBase living) {
                        anchors.addAll(MultipartEntitySupport.ownedParts(living));
                    }
                    for (int index = 0; index < 9; index++) {
                        Entity anchor = anchors.isEmpty() ? null
                            : anchors.get(Minecraft.getMinecraft().theWorld.rand.nextInt(anchors.size()));
                        double effectX = anchor == null ? x : anchor.posX;
                        double effectY = anchor == null ? y : anchor.posY;
                        double effectZ = anchor == null ? z : anchor.posZ;
                        double width = anchor == null ? 0.8 : Math.max(0.8, anchor.width);
                        double height = anchor == null ? 1.5 : Math.max(0.8, anchor.height);
                        IceShardEffects.spawnImpact(
                            Minecraft.getMinecraft().theWorld,
                            effectX + (Minecraft.getMinecraft().theWorld.rand.nextDouble() - 0.5) * width,
                            effectY + Minecraft.getMinecraft().theWorld.rand.nextDouble() * height,
                            effectZ + (Minecraft.getMinecraft().theWorld.rand.nextDouble() - 0.5) * width);
                    }
                    return;
                }
                Entity entity = Minecraft.getMinecraft().theWorld.getEntityByID(entityId);
                if (SpellIds.PLAGUE_OF_DARKNESS.equals(effectId) || SpellIds.FORESTS_CURSE.equals(effectId)) {
                    industries.angelic.uraltezauber.client.particle.MasterSpellEffects
                        .curseHit(entity, SpellIds.FORESTS_CURSE.equals(effectId));
                    return;
                }
                if (EntityLightningHammer.HEAVY_IMPACT_EFFECT.equals(effectId)) {
                    double radius = 10;
                    if (entity instanceof EntityLightningHammer hammer) {
                        hammer.landOnClient(x, y, z);
                        radius = hammer.getRadius();
                    }
                    industries.angelic.uraltezauber.client.particle.MasterSpellEffects.area(effectId, x, y, z, radius);
                    return;
                }
                if (SpellIds.SIXTH_SENSE.equals(effectId)) {
                    if (entity instanceof net.minecraft.entity.EntityLivingBase living) {
                        SixthSenseOverlay.playActivation(living);
                    }
                    return;
                }
                if (SpellIds.BANISH.equals(effectId)) {
                    BanishEffects.spawnDeparture(
                        Minecraft.getMinecraft().theWorld,
                        entity instanceof net.minecraft.entity.EntityLivingBase living ? living : null,
                        x,
                        y,
                        z);
                    return;
                }
                if (SpellIds.FORCEFIELD.equals(effectId)) {
                    industries.angelic.uraltezauber.client.particle.MasterSpellEffects.forcefieldImpact(x, y, z);
                    return;
                }
                if (SpellEffectIds.FORCEFIELD_SHATTER.equals(effectId)) {
                    if (entity instanceof industries.angelic.uraltezauber.common.entity.EntityForcefield field) {
                        industries.angelic.uraltezauber.client.render.ForcefieldBreak
                            .start(field.worldObj, field.posX, field.posY, field.posZ, field.getRadius(), x, y, z);
                        // The break draws the field from now on
                        field.setDead();
                    }
                    return;
                }
                if (SpellIds.BLINK.equals(effectId)) {
                    BlinkEffects.spawnDeparture(Minecraft.getMinecraft().theWorld, entity, x, y, z);
                    return;
                }
                if (SpellEffectIds.BLINK_ARRIVAL.equals(effectId)) {
                    BlinkEffects.spawnArrival(Minecraft.getMinecraft().theWorld, entity, x, y, z);
                    return;
                }
                if (SpellIds.INTIMIDATE.equals(effectId)) {
                    IntimidateEffects.spawn(
                        Minecraft.getMinecraft().theWorld,
                        entity instanceof net.minecraft.entity.EntityLivingBase living ? living : null,
                        x,
                        y,
                        z);
                    return;
                }
                if (SpellIds.METAMORPHOSIS.equals(effectId)) {
                    MetamorphosisEffects.spawn(
                        Minecraft.getMinecraft().theWorld,
                        entity instanceof net.minecraft.entity.EntityLivingBase living ? living : null,
                        x,
                        y,
                        z);
                    return;
                }
                if (SpellIds.CONJURE_SWORD.equals(effectId) || SpellIds.CONJURE_PICKAXE.equals(effectId)
                    || SpellIds.CONJURE_BOW.equals(effectId)
                    || SpellIds.CONJURE_ARMOUR.equals(effectId)) {
                    ConjurationEffects.spawn(
                        Minecraft.getMinecraft().theWorld,
                        entity instanceof net.minecraft.entity.EntityLivingBase living ? living : null,
                        x,
                        y,
                        z,
                        effectId);
                    return;
                }
                if (SpellIds.FLAMECATCHER.equals(effectId)) {
                    if (entity instanceof net.minecraft.entity.EntityLivingBase living) {
                        FlamingAxeEffects.spawn(Minecraft.getMinecraft().theWorld, living, x, y, z);
                    } else {
                        industries.angelic.uraltezauber.client.render.FirebombShockwaves
                            .spawnFlash(Minecraft.getMinecraft().theWorld, x, y, z, 1, 0.55F, 0.05F, 1.3F);
                    }
                    return;
                }
                if (SpellIds.FLAMING_AXE.equals(effectId)) {
                    FlamingAxeEffects.spawn(
                        Minecraft.getMinecraft().theWorld,
                        entity instanceof net.minecraft.entity.EntityLivingBase living ? living : null,
                        x,
                        y,
                        z);
                    return;
                }
                if (SpellIds.FROST_AXE.equals(effectId)) {
                    FrostAxeEffects.spawn(
                        Minecraft.getMinecraft().theWorld,
                        entity instanceof net.minecraft.entity.EntityLivingBase living ? living : null,
                        x,
                        y,
                        z);
                    return;
                }
                if (entity instanceof net.minecraft.entity.EntityLivingBase living) {
                    if (EnhancedVisualsDamage.screenEffects && living == Minecraft.getMinecraft().thePlayer)
                        EnhancedVisualsMarks.landed(effectId);
                    if (industries.angelic.uraltezauber.client.particle.UtilitySpellEffects.buff(effectId, living))
                        return;
                    if (SpellIds.HEAL.equals(effectId) || SpellIds.HEAL_ALLY.equals(effectId)
                        || SpellIds.GROUP_HEAL.equals(effectId)
                        || SpellIds.GREATER_HEAL.equals(effectId)) {
                        HealEffects.spawn(living, effectId, scale);
                    } else if (SpellIds.IRONFLESH.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, SpellIds.IRONFLESH);
                    } else if (SpellIds.DIAMONDFLESH.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, 0.1F, 0.7F, 1);
                    } else if (SpellIds.FONT_OF_VITALITY.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, 1, 0.8F, 0.3F);
                    } else if (SpellIds.TRANSIENCE.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 20, SpellIds.TRANSIENCE);
                    } else if (SpellIds.LIGHTNING_RAY.equals(effectId)) {
                        LightningRayEffects.spawnImpact(living);
                    } else if (SpellIds.CURE_EFFECTS.equals(effectId)) {
                        CureEffectsEffects.spawn(living);
                    } else if (SpellIds.DARKVISION.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, SpellIds.DARKVISION);
                    } else if (SpellIds.AGILITY.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, SpellIds.AGILITY);
                    } else if (SpellIds.REPLENISH_HUNGER.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, SpellIds.REPLENISH_HUNGER);
                    } else if (SpellIds.OAKFLESH.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, SpellIds.OAKFLESH);
                    } else if (SpellIds.FIRE_RESISTANCE.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, 1, 0.5F, 0);
                    } else if (SpellIds.FIRESKIN.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, 1, 0.5F, 0);
                    } else if (SpellIds.ICE_SHROUD.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, 0.3F, 0.5F, 1);
                    } else if (SpellIds.STATIC_AURA.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, SpellIds.STATIC_AURA);
                    } else if (SpellIds.WATER_BREATHING.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, 0.3F, 0.3F, 1);
                    } else if (SpellIds.INVISIBILITY.equals(effectId)) {
                        BuffSpellEffects.spawn(living, 10, SpellIds.INVISIBILITY);
                    } else if (SpellIds.IMBUE_WEAPON.equals(effectId) || SpellIds.FLAMING_WEAPON.equals(effectId)
                        || SpellIds.FREEZING_WEAPON.equals(effectId)) {
                            ImbueWeaponEffects.spawn(living, effectId);
                        } else if (SpellIds.INVOKE_WEATHER.equals(effectId)) {
                            InvokeWeatherEffects.spawn(living);
                        } else if (SpellIds.MIND_TRICK.equals(effectId)) {
                            MindTrickEffects.spawn(living);
                        } else if (SpellIds.MIND_CONTROL.equals(effectId)) {
                            MindControlEffects.spawn(living);
                        } else if (SpellIds.LEAP.equals(effectId)) {
                            LeapEffects.spawn(living.worldObj, x, y, z);
                        }
                }
            });
    }

    @Override
    public void handleMagicStats(industries.angelic.uraltezauber.common.network.PacketMagicStats message) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                EntityPlayer player = Minecraft.getMinecraft().thePlayer;
                if (player != null) message.apply(player);
            });
    }

    @Override
    public void handleSustainedCasts(industries.angelic.uraltezauber.common.network.PacketSustainedCasts message) {
        Minecraft.getMinecraft()
            .func_152344_a(
                () -> { industries.angelic.uraltezauber.client.gui.SustainedIndicator.set(message.getEntries()); });
    }

    @Override
    public void handleMagicPresence(industries.angelic.uraltezauber.common.network.PacketMagicPresence message) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                Minecraft minecraft = Minecraft.getMinecraft();
                if (minecraft.theWorld == null) return;
                // Only others: a mage's own magic comes whole, in the stats packet
                if (minecraft.theWorld.getEntityByID(message.getEntityId()) instanceof EntityLivingBase other
                    && other != minecraft.thePlayer) message.apply(other);
            });
    }

    @Override
    public void openMagicEditor() {
        Minecraft.getMinecraft()
            .func_152344_a(
                () -> Minecraft.getMinecraft()
                    .displayGuiScreen(new industries.angelic.uraltezauber.client.gui.GuiMagicEditor()));
    }

    @Override
    public void handleRiftCores() {
        if (Loader.isModLoaded("dimdoors")) Minecraft.getMinecraft()
            .func_152344_a(DimDoorsRiftCores::highlight);
    }

    @Override
    public void handleCastCue(industries.angelic.uraltezauber.common.network.PacketCastCue.Cue cue) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> industries.angelic.uraltezauber.client.gui.CastCue.show(cue));
    }

    @Override
    public void handleStatusMessage(String translationKey) {
        Minecraft.getMinecraft()
            .func_152344_a(
                () -> Minecraft.getMinecraft().ingameGUI
                    .func_110326_a(net.minecraft.client.resources.I18n.format(translationKey), false));
    }

    @Override
    public void handleResurrectionStatus(int entityId, int remaining) {
        Minecraft.getMinecraft()
            .func_152344_a(
                () -> industries.angelic.uraltezauber.client.gui.AmuletResurrectionGui.status(entityId, remaining));
    }

    @Override
    public void handleSpellAreaEffect(ResourceLocation effectId, double x, double y, double z, double radius) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (industries.angelic.uraltezauber.common.block.BlockManaWell.BURST.equals(effectId)) {
                    CrystalFlowerEffects.burst(Minecraft.getMinecraft().theWorld, x, y, z, radius);
                    return;
                }
                if (industries.angelic.uraltezauber.client.particle.UtilitySpellEffects.area(effectId, x, y, z, radius))
                    return;
                var spell = SpellDataManager.current()
                    .get(effectId);
                if (spell != null && spell.getType() == industries.angelic.uraltezauber.api.spell.SpellType.MINION) {
                    industries.angelic.uraltezauber.client.particle.SummonEffects.arrive(spell, x, y, z, radius);
                    return;
                }
                if (SpellIds.COMBUSTION_RUNE.equals(effectId)) {
                    industries.angelic.uraltezauber.client.particle.SigilEffects
                        .blast(Minecraft.getMinecraft().theWorld, x, y, z, radius);
                } else if (SpellIds.ICE_AGE.equals(effectId)) {
                    industries.angelic.uraltezauber.client.particle.IceAgeEffects
                        .spawn(Minecraft.getMinecraft().theWorld, x, y, z, radius);
                } else if (industries.angelic.uraltezauber.client.particle.MasterSpellEffects.handles(effectId)) {
                    industries.angelic.uraltezauber.client.particle.MasterSpellEffects.area(effectId, x, y, z, radius);
                } else
                    if (SpellIds.INVIGORATING_PRESENCE.equals(effectId) && Minecraft.getMinecraft().theWorld != null) {
                        InvigoratingPresenceEffects.spawn(Minecraft.getMinecraft().theWorld, x, y, z, radius);
                    } else if (SpellIds.DETONATE.equals(effectId) && Minecraft.getMinecraft().theWorld != null) {
                        DetonateEffects.spawnExplosion(Minecraft.getMinecraft().theWorld, x, y, z);
                    } else if (SpellIds.LIGHTNING_PULSE.equals(effectId) && Minecraft.getMinecraft().theWorld != null) {
                        LightningPulseEffects.spawn(Minecraft.getMinecraft().theWorld, x, y, z, radius);
                    }
            });
    }

    private static void hideConjuredItemsFromNei() {
        if (!cpw.mods.fml.common.Loader.isModLoaded("NotEnoughItems")) {
            return;
        }
        try {
            Class.forName("codechicken.nei.api.API")
                .getMethod("hideItem", ItemStack.class)
                .invoke(null, new ItemStack(ModItems.SPECTRAL_SWORD));
            Class.forName("codechicken.nei.api.API")
                .getMethod("hideItem", ItemStack.class)
                .invoke(null, new ItemStack(ModItems.SPECTRAL_PICKAXE));
            Class.forName("codechicken.nei.api.API")
                .getMethod("hideItem", ItemStack.class)
                .invoke(null, new ItemStack(ModItems.SPECTRAL_BOW));
            Class.forName("codechicken.nei.api.API")
                .getMethod("hideItem", ItemStack.class)
                .invoke(null, new ItemStack(ModItems.FLAMECATCHER));
            Class.forName("codechicken.nei.api.API")
                .getMethod("hideItem", ItemStack.class)
                .invoke(null, new ItemStack(ModItems.FLAMING_AXE));
            Class.forName("codechicken.nei.api.API")
                .getMethod("hideItem", ItemStack.class)
                .invoke(null, new ItemStack(ModItems.FROST_AXE));
        } catch (ReflectiveOperationException | LinkageError exception) {
            UralteZauber.LOG.warn("Unable to hide conjured spectral items from NEI", exception);
        }
    }

    @Override
    public void handleBombEffect(ResourceLocation effectId, double x, double y, double z, float blastMultiplier,
        int[] secondaryTargetIds) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (SpellIds.SMOKE_BOMB.equals(effectId)) {
                    SmokeBombEffects.spawn(x, y, z, blastMultiplier);
                } else if (SpellIds.FIREBOMB.equals(effectId)) {
                    FirebombEffects.spawn(x, y, z, blastMultiplier);
                } else if (SpellIds.POISON_BOMB.equals(effectId)) {
                    PoisonBombEffects.spawn(x, y, z, blastMultiplier);
                } else if (SpellIds.ICE_CHARGE.equals(effectId)) {
                    IceChargeEffects.spawn(x, y, z, blastMultiplier);
                } else if (SpellIds.SPARK_BOMB.equals(effectId)) {
                    SparkBombEffects.spawn(x, y, z, blastMultiplier, secondaryTargetIds);
                } else if (SpellIds.LIGHTNING_SIGIL.equals(effectId)) {
                    LightningSigilEffects.spawnChain(x, y, z, secondaryTargetIds);
                } else if (SpellIds.FORCE_ORB.equals(effectId)) {
                    ForceOrbEffects.spawn(x, y, z, blastMultiplier);
                }
            });
    }

    @Override
    public void handleFrozenEntityState(int entityId, FrozenEntityState.Snapshot snapshot,
        java.util.List<MultipartEntitySupport.PartSnapshot> partSnapshots) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (Minecraft.getMinecraft().theWorld == null) {
                    return;
                }
                Entity entity = Minecraft.getMinecraft().theWorld.getEntityByID(entityId);
                if (entity instanceof net.minecraft.entity.EntityLivingBase living) {
                    // The player standing on a statue that floats moves with it, once its parts have moved too
                    double previousY = living.posY;
                    List<Entity> riders = snapshot.frozen() && FrozenEntityState.isFrozen(living)
                        ? StatueRiders.standingOn(living)
                        : Collections.emptyList();
                    List<MultipartEntitySupport.PartSnapshot> visualParts = snapshot.frozen()
                        && MultipartEntitySupport.preservesClientVisualPose(living)
                            ? MultipartEntitySupport.snapshotCurrentParts(living)
                            : Collections.emptyList();
                    if (!visualParts.isEmpty() && FrozenEntityState.isFrozen(living)) {
                        double dy = snapshot.y() - living.posY;
                        List<MultipartEntitySupport.PartSnapshot> shifted = new java.util.ArrayList<>();
                        for (var part : visualParts) shifted.add(
                            new MultipartEntitySupport.PartSnapshot(
                                part.entityId(),
                                part.partIndex(),
                                part.x(),
                                part.y() + dy,
                                part.z(),
                                part.yaw(),
                                part.pitch(),
                                part.headYaw(),
                                part.bodyYaw(),
                                part.animationTicks(),
                                part.box()));
                        visualParts = shifted;
                    }
                    FrozenEntityState.Snapshot visualOwner = visualParts.isEmpty() ? snapshot
                        : new FrozenEntityState.Snapshot(
                            snapshot.material(),
                            snapshot.expiresAt(),
                            snapshot.hitsRemaining(),
                            snapshot.dimension(),
                            living.posX,
                            FrozenEntityState.isFrozen(living) ? snapshot.y() : living.posY,
                            living.posZ,
                            living.rotationYaw,
                            living.rotationPitch,
                            living.rotationYawHead,
                            living.renderYawOffset);
                    visualOwner = StatuePoseCache.applyFrozenState(living, visualOwner);
                    FrozenEntityState.applyClient(living, visualOwner);
                    MultipartEntitySupport
                        .applyClientSnapshots(living, visualParts.isEmpty() ? partSnapshots : visualParts);
                    StatueRiders.carry(living, riders, living.posY - previousY);
                }
            });
    }

    @Override
    public void handleTransportationEffect(int x, int y, int z, int dismountEntityId) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> TransportationEffects.spawn(x, y, z, dismountEntityId));
    }

    @Override
    public void handleClairvoyancePath(ClairvoyancePath path, int durationTicks) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> ClairvoyancePathEffects.spawn(path, durationTicks));
    }

    @Override
    public void handleContinuousCastState(int casterEntityId, ResourceLocation spellId, boolean casting) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> ContinuousSpellSounds.INSTANCE.setCasting(casterEntityId, spellId, casting));
    }

    @Override
    public void handlePositionalContinuousCastState(UUID sessionId, ResourceLocation spellId, double x, double y,
        double z, boolean casting) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> ContinuousSpellSounds.INSTANCE.setCasting(sessionId, spellId, x, y, z, casting));
    }

    @Override
    public void handleWandUseState(ResourceLocation spellId, int chargeTicks, boolean active) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> WandChargeEffects.INSTANCE.setActive(spellId, chargeTicks, active));
    }
}
