package org.fentanylsolutions.uraltezauber;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.client.ClientConnectionEvents;
import org.fentanylsolutions.uraltezauber.client.audio.ContinuousSpellSounds;
import org.fentanylsolutions.uraltezauber.client.audio.WandChargeEffects;
import org.fentanylsolutions.uraltezauber.client.entity.EntityHealBuffFX;
import org.fentanylsolutions.uraltezauber.client.entity.EntityLightningArcFX;
import org.fentanylsolutions.uraltezauber.client.gui.GuiSpellBook;
import org.fentanylsolutions.uraltezauber.client.gui.WandHud;
import org.fentanylsolutions.uraltezauber.client.input.WandControls;
import org.fentanylsolutions.uraltezauber.client.particle.CrystalFlowerEffects;
import org.fentanylsolutions.uraltezauber.client.particle.CureEffectsEffects;
import org.fentanylsolutions.uraltezauber.client.particle.FireboltEffects;
import org.fentanylsolutions.uraltezauber.client.particle.FirebombEffects;
import org.fentanylsolutions.uraltezauber.client.particle.FlameRayEffects;
import org.fentanylsolutions.uraltezauber.client.particle.FrostRayEffects;
import org.fentanylsolutions.uraltezauber.client.particle.HealEffects;
import org.fentanylsolutions.uraltezauber.client.particle.IceShardEffects;
import org.fentanylsolutions.uraltezauber.client.particle.LeapEffects;
import org.fentanylsolutions.uraltezauber.client.particle.MagicMissileEffects;
import org.fentanylsolutions.uraltezauber.client.particle.MindTrickEffects;
import org.fentanylsolutions.uraltezauber.client.particle.MinionEffects;
import org.fentanylsolutions.uraltezauber.client.particle.PocketFurnaceEffects;
import org.fentanylsolutions.uraltezauber.client.particle.RaySpellEffects;
import org.fentanylsolutions.uraltezauber.client.particle.SmokeBombEffects;
import org.fentanylsolutions.uraltezauber.client.particle.SnareEffects;
import org.fentanylsolutions.uraltezauber.client.particle.ThunderboltEffects;
import org.fentanylsolutions.uraltezauber.client.particle.TransportationEffects;
import org.fentanylsolutions.uraltezauber.client.particle.TransportationStoneEffects;
import org.fentanylsolutions.uraltezauber.client.render.FirebombShockwaves;
import org.fentanylsolutions.uraltezauber.client.render.MagicLightHighlights;
import org.fentanylsolutions.uraltezauber.client.render.RenderBlank;
import org.fentanylsolutions.uraltezauber.client.render.RenderBomb;
import org.fentanylsolutions.uraltezauber.client.render.RenderFireSigil;
import org.fentanylsolutions.uraltezauber.client.render.RenderHealBuff;
import org.fentanylsolutions.uraltezauber.client.render.RenderLightningArc;
import org.fentanylsolutions.uraltezauber.client.render.RenderMagicArrow;
import org.fentanylsolutions.uraltezauber.client.render.RenderMagicMissile;
import org.fentanylsolutions.uraltezauber.client.render.RenderMagicProjectile;
import org.fentanylsolutions.uraltezauber.client.render.RenderPocketFurnace;
import org.fentanylsolutions.uraltezauber.client.render.RenderSnowGolemMinion;
import org.fentanylsolutions.uraltezauber.client.render.RenderZombieMinion;
import org.fentanylsolutions.uraltezauber.client.render.TileEntityArcaneWorkbenchRenderer;
import org.fentanylsolutions.uraltezauber.client.render.TileEntityMagicLightRenderer;
import org.fentanylsolutions.uraltezauber.client.render.TransportationMarkers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDart;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFireSigil;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFirebolt;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFirebomb;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceShard;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLargeMagicFireball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicMissile;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPocketFurnace;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySmokeBomb;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySnowGolemMinion;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellSnowball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityThunderbolt;
import org.fentanylsolutions.uraltezauber.common.entity.EntityZombieMinion;
import org.fentanylsolutions.uraltezauber.common.network.NetworkProtocol;
import org.fentanylsolutions.uraltezauber.common.network.PacketPlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.network.PacketSpellGlyphData;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityMagicLight;
import org.fentanylsolutions.uraltezauber.common.world.SpellGlyphData;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@SuppressWarnings("unused")
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        try {
            ConfigurationManager.registerConfig(ClientConfig.class);
        } catch (ConfigException exception) {
            throw new IllegalStateException("Unable to register Uralte Zauber client configuration", exception);
        }
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        WandControls.init();
        WandHud.init();
        ContinuousSpellSounds.init();
        WandChargeEffects.init();
        TransportationMarkers.init();
        MagicLightHighlights.init();
        FirebombShockwaves.init();
        FMLCommonHandler.instance()
            .bus()
            .register(ClientConnectionEvents.INSTANCE);
        MinecraftForge.EVENT_BUS.register(MagicMissileEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FlameRayEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(FrostRayEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(IceShardEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SmokeBombEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(SnareEffects.INSTANCE);
        MinecraftForge.EVENT_BUS.register(TransportationStoneEffects.INSTANCE);
        RenderingRegistry.registerEntityRenderingHandler(EntityMagicMissile.class, new RenderMagicMissile());
        ResourceLocation fireballTexture = new ResourceLocation(
            UralteZauber.MODID,
            "textures/entity/magic_fireball.png");
        RenderingRegistry.registerEntityRenderingHandler(
            EntityMagicFireball.class,
            new RenderMagicProjectile(0.7F, fireballTexture, false));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityLargeMagicFireball.class,
            new RenderMagicProjectile(1.5F, fireballTexture, false));
        RenderingRegistry.registerEntityRenderingHandler(
            EntitySmokeBomb.class,
            new RenderBomb(new ResourceLocation(UralteZauber.MODID, "textures/items/smoke_bomb.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityFirebomb.class,
            new RenderBomb(new ResourceLocation(UralteZauber.MODID, "textures/items/firebomb.png"), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(EntityFireSigil.class, new RenderFireSigil());
        RenderingRegistry.registerEntityRenderingHandler(EntityPocketFurnace.class, new RenderPocketFurnace());
        RenderingRegistry.registerEntityRenderingHandler(
            EntityFirebolt.class,
            new RenderMagicProjectile(
                0.2F,
                new ResourceLocation(UralteZauber.MODID, "textures/entity/firebolt.png"),
                false));
        RenderingRegistry.registerEntityRenderingHandler(EntitySpellSnowball.class, new RenderSnowball(Items.snowball));
        RenderingRegistry.registerEntityRenderingHandler(EntityThunderbolt.class, new RenderBlank());
        RenderingRegistry.registerEntityRenderingHandler(
            EntityDart.class,
            new RenderMagicArrow(
                new ResourceLocation(UralteZauber.MODID, "textures/entity/dart.png"),
                false,
                8,
                2,
                16,
                5,
                true));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityIceShard.class,
            new RenderMagicArrow(
                new ResourceLocation(UralteZauber.MODID, "textures/entity/ice_shard.png"),
                false,
                8,
                2,
                16,
                5,
                false));
        RenderingRegistry.registerEntityRenderingHandler(EntityZombieMinion.class, new RenderZombieMinion());
        RenderingRegistry.registerEntityRenderingHandler(EntitySnowGolemMinion.class, new RenderSnowGolemMinion());
        RenderingRegistry.registerEntityRenderingHandler(EntityLightningArcFX.class, new RenderLightningArc());
        RenderingRegistry.registerEntityRenderingHandler(EntityHealBuffFX.class, new RenderHealBuff());
        ClientRegistry
            .bindTileEntitySpecialRenderer(TileEntityArcaneWorkbench.class, new TileEntityArcaneWorkbenchRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityMagicLight.class, new TileEntityMagicLightRenderer());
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
                    PlayerSpellData.getOrCreate(player)
                        .readSyncData(message.getData(), SpellDataManager.current());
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
    public void handleSpellRayEffect(ResourceLocation effectId, Vec3 origin, Vec3 direction, double distance,
        int targetEntityId) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> RaySpellEffects.spawn(effectId, origin, direction, distance, targetEntityId));
    }

    @Override
    public void handleSpellEntityEffect(ResourceLocation effectId, int entityId, double x, double y, double z) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (Minecraft.getMinecraft().theWorld == null) {
                    return;
                }
                if (SpellIds.ICE_SHARD.equals(effectId)) {
                    IceShardEffects.spawnImpact(Minecraft.getMinecraft().theWorld, x, y, z);
                    return;
                }
                Entity entity = Minecraft.getMinecraft().theWorld.getEntityByID(entityId);
                if (entity instanceof net.minecraft.entity.EntityLivingBase living) {
                    if (SpellIds.HEAL.equals(effectId)) {
                        HealEffects.spawn(living);
                    } else if (SpellIds.CURE_EFFECTS.equals(effectId)) {
                        CureEffectsEffects.spawn(living);
                    } else if (SpellIds.MIND_TRICK.equals(effectId)) {
                        MindTrickEffects.spawn(living);
                    } else if (SpellIds.LEAP.equals(effectId)) {
                        LeapEffects.spawn(living.worldObj, x, y, z);
                    }
                }
            });
    }

    @Override
    public void handleBombEffect(ResourceLocation effectId, double x, double y, double z, float blastMultiplier) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (SpellIds.SMOKE_BOMB.equals(effectId)) {
                    SmokeBombEffects.spawn(x, y, z, blastMultiplier);
                } else if (SpellIds.FIREBOMB.equals(effectId)) {
                    FirebombEffects.spawn(x, y, z, blastMultiplier);
                }
            });
    }

    @Override
    public void handleTransportationEffect(int x, int y, int z, int dismountEntityId) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> TransportationEffects.spawn(x, y, z, dismountEntityId));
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
