package industries.angelic.uraltezauber.common.network;

import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.transportation.TransportationDestination;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.clairvoyance.ClairvoyancePath;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.entity.EntitySigil;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.world.SpellGlyphData;

public final class UralteZauberNetwork {

    private static final int MAX_QUEUED_SERVER_TASKS = 4096;
    private static final int MAX_SERVER_TASKS_PER_TICK = 1024;
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(UralteZauber.MODID);
    private static final Queue<Runnable> SERVER_TASKS = new ArrayBlockingQueue<>(MAX_QUEUED_SERVER_TASKS);

    private static boolean initialized;

    public static void init() {
        if (initialized) {
            throw new IllegalStateException("Uralte Zauber network is already initialized");
        }
        initialized = true;
        CHANNEL.registerMessage(
            PacketPossessionMotion.Handler.class,
            PacketPossessionMotion.class,
            NetworkProtocol.POSSESSION_MOTION_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketPossessionState.Handler.class,
            PacketPossessionState.class,
            NetworkProtocol.POSSESSION_STATE_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketPossessionInput.Handler.class,
            PacketPossessionInput.class,
            NetworkProtocol.POSSESSION_INPUT_PACKET_ID,
            Side.SERVER);
        CHANNEL.registerMessage(
            PacketArcaneLockState.Handler.class,
            PacketArcaneLockState.class,
            NetworkProtocol.ARCANE_LOCK_STATE_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketMobileArcaneLock.Handler.class,
            PacketMobileArcaneLock.class,
            NetworkProtocol.MOBILE_ARCANE_LOCK_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketTimeDilation.Handler.class,
            PacketTimeDilation.class,
            NetworkProtocol.TIME_DILATION_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketContainmentAnchor.Handler.class,
            PacketContainmentAnchor.class,
            NetworkProtocol.CONTAINMENT_ANCHOR_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketChargeState.Handler.class,
            PacketChargeState.class,
            NetworkProtocol.CHARGE_STATE_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketServerHello.Handler.class,
            PacketServerHello.class,
            NetworkProtocol.SERVER_HELLO_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketClientHello.Handler.class,
            PacketClientHello.class,
            NetworkProtocol.CLIENT_HELLO_PACKET_ID,
            Side.SERVER);
        CHANNEL.registerMessage(
            PacketCastHeldWand.Handler.class,
            PacketCastHeldWand.class,
            NetworkProtocol.CAST_HELD_WAND_PACKET_ID,
            Side.SERVER);
        CHANNEL.registerMessage(
            PacketCycleHeldWand.Handler.class,
            PacketCycleHeldWand.class,
            NetworkProtocol.CYCLE_HELD_WAND_PACKET_ID,
            Side.SERVER);
        CHANNEL.registerMessage(
            PacketPlayerSpellData.Handler.class,
            PacketPlayerSpellData.class,
            NetworkProtocol.PLAYER_SPELL_DATA_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketSpellGlyphData.Handler.class,
            PacketSpellGlyphData.class,
            NetworkProtocol.SPELL_GLYPH_DATA_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketSpellRayEffect.Handler.class,
            PacketSpellRayEffect.class,
            NetworkProtocol.SPELL_RAY_EFFECT_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketSpellEntityEffect.Handler.class,
            PacketSpellEntityEffect.class,
            NetworkProtocol.SPELL_ENTITY_EFFECT_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketContinuousCastState.Handler.class,
            PacketContinuousCastState.class,
            NetworkProtocol.CONTINUOUS_CAST_STATE_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketWandUseState.Handler.class,
            PacketWandUseState.class,
            NetworkProtocol.WAND_USE_STATE_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketBombEffect.Handler.class,
            PacketBombEffect.class,
            NetworkProtocol.BOMB_EFFECT_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketPositionalContinuousCastState.Handler.class,
            PacketPositionalContinuousCastState.class,
            NetworkProtocol.POSITIONAL_CONTINUOUS_CAST_STATE_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketTransportationEffect.Handler.class,
            PacketTransportationEffect.class,
            NetworkProtocol.TRANSPORTATION_EFFECT_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketFrozenEntityState.Handler.class,
            PacketFrozenEntityState.class,
            NetworkProtocol.FROZEN_ENTITY_STATE_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketClairvoyancePath.Handler.class,
            PacketClairvoyancePath.class,
            NetworkProtocol.CLAIRVOYANCE_PATH_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketSpellAreaEffect.Handler.class,
            PacketSpellAreaEffect.class,
            NetworkProtocol.SPELL_AREA_EFFECT_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketStatusMessage.Handler.class,
            PacketStatusMessage.class,
            NetworkProtocol.STATUS_MESSAGE_PACKET_ID,
            Side.CLIENT);
        FMLCommonHandler.instance()
            .bus()
            .register(new UralteZauberNetwork());
        CHANNEL.registerMessage(
            PacketResurrectionStatus.Handler.class,
            PacketResurrectionStatus.class,
            NetworkProtocol.RESURRECTION_STATUS_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketResurrectSelf.Handler.class,
            PacketResurrectSelf.class,
            NetworkProtocol.RESURRECT_SELF_PACKET_ID,
            Side.SERVER);
        CHANNEL.registerMessage(
            PacketRiftCores.Handler.class,
            PacketRiftCores.class,
            NetworkProtocol.RIFT_CORES_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketMagicStats.Handler.class,
            PacketMagicStats.class,
            NetworkProtocol.MAGIC_STATS_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketChannelCast.Handler.class,
            PacketChannelCast.class,
            NetworkProtocol.CHANNEL_CAST_PACKET_ID,
            Side.SERVER);
        CHANNEL.registerMessage(
            PacketMagicCommand.Handler.class,
            PacketMagicCommand.class,
            NetworkProtocol.MAGIC_COMMAND_PACKET_ID,
            Side.SERVER);
        CHANNEL.registerMessage(
            PacketOpenMagicEditor.Handler.class,
            PacketOpenMagicEditor.class,
            NetworkProtocol.OPEN_MAGIC_EDITOR_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketMagicPresence.Handler.class,
            PacketMagicPresence.class,
            NetworkProtocol.MAGIC_PRESENCE_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketCastCue.Handler.class,
            PacketCastCue.class,
            NetworkProtocol.CAST_CUE_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketSustainedCasts.Handler.class,
            PacketSustainedCasts.class,
            NetworkProtocol.SUSTAINED_CASTS_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketDispelLooked.Handler.class,
            PacketDispelLooked.class,
            NetworkProtocol.DISPEL_LOOKED_PACKET_ID,
            Side.SERVER);
    }

    /** Tells a player what they keep standing and what each costs a second. */
    public static void sendSustainedCasts(EntityPlayerMP player,
        java.util.List<industries.angelic.uraltezauber.common.magic.SustainedCasts.Entry> entries) {
        CHANNEL.sendTo(new PacketSustainedCasts(entries), player);
    }

    /** Asks the server to carry out {@code /uzmagic} with these arguments for the player, from the magic editor. */
    public static void sendMagicCommand(String... arguments) {
        CHANNEL.sendToServer(new PacketMagicCommand(arguments));
    }

    public static void openMagicEditor(EntityPlayerMP player) {
        if (player.playerNetServerHandler != null) CHANNEL.sendTo(new PacketOpenMagicEditor(), player);
    }

    public static void syncMagicStats(EntityPlayerMP player) {
        industries.angelic.uraltezauber.common.magic.MagicStats stats = industries.angelic.uraltezauber.common.magic.MagicStats
            .get(player);
        if (stats != null && player.playerNetServerHandler != null) CHANNEL.sendTo(new PacketMagicStats(stats), player);
    }

    /** Sends what others can sense of this mage to everyone who sees them. */
    public static void syncMagicPresence(EntityPlayerMP player) {
        industries.angelic.uraltezauber.common.magic.MagicStats stats = industries.angelic.uraltezauber.common.magic.MagicStats
            .get(player);
        if (stats == null || !(player.worldObj instanceof net.minecraft.world.WorldServer world)) return;
        PacketMagicPresence packet = new PacketMagicPresence(player.getEntityId(), stats);
        for (EntityPlayer viewer : world.getEntityTracker()
            .getTrackingPlayers(player))
            if (viewer instanceof EntityPlayerMP watcher && watcher.playerNetServerHandler != null)
                CHANNEL.sendTo(packet, watcher);
    }

    /** Sends what can be sensed of {@code mage} to one player who has just come to see them. */
    public static void syncMagicPresenceTo(EntityPlayer mage, EntityPlayerMP viewer) {
        industries.angelic.uraltezauber.common.magic.MagicStats stats = industries.angelic.uraltezauber.common.magic.MagicStats
            .get(mage);
        if (stats != null && viewer.playerNetServerHandler != null)
            CHANNEL.sendTo(new PacketMagicPresence(mage.getEntityId(), stats), viewer);
    }

    /** Sends what can be sensed of a creature that is not a player to one player who sees it. */
    public static void syncMobMagicTo(EntityLivingBase creature, EntityPlayerMP viewer) {
        if (viewer.playerNetServerHandler != null) CHANNEL.sendTo(
            new PacketMagicPresence(
                creature.getEntityId(),
                industries.angelic.uraltezauber.common.magic.MobMagic.affinities(creature)),
            viewer);
    }

    /** Asks the server to let go the player's sustained spell that the entity with this id shows. */
    public static void requestDispelEntity(int entityId) {
        CHANNEL.sendToServer(PacketDispelLooked.entity(entityId));
    }

    /** Asks the server to let go the player's sustained spell that the block here shows. */
    public static void requestDispelBlock(int x, int y, int z) {
        CHANNEL.sendToServer(PacketDispelLooked.block(x, y, z));
    }

    public static void requestChannelCast(CastingHand hand, ResourceLocation spell, int notch,
        industries.angelic.uraltezauber.common.magic.ChanneledCasting.Action action) {
        CHANNEL.sendToServer(new PacketChannelCast(hand, spell, notch, action));
    }

    public static void sendResurrectionStatus(EntityPlayerMP player, int remaining) {
        CHANNEL.sendTo(new PacketResurrectionStatus(player.getEntityId(), remaining), player);
    }

    public static void sendRiftCores(EntityPlayerMP player) {
        CHANNEL.sendTo(new PacketRiftCores(), player);
    }

    public static void requestSelfResurrection() {
        CHANNEL.sendToServer(new PacketResurrectSelf());
    }

    public static void sendClientHello(String spellDataHash) {
        CHANNEL.sendToServer(new PacketClientHello(NetworkProtocol.VERSION, spellDataHash));
    }

    public static void sendArcaneLockState(EntityPlayerMP player, int dimension, int x, int y, int z, boolean locked) {
        CHANNEL.sendTo(new PacketArcaneLockState(dimension, x, y, z, locked), player);
    }

    public static void sendArcaneLockPulse(EntityPlayerMP player, int dimension, int x, int y, int z) {
        CHANNEL.sendTo(new PacketArcaneLockState(dimension, x, y, z, 2), player);
    }

    public static void broadcastArcaneLockState(World world, int x, int y, int z, boolean locked) {
        if (world instanceof net.minecraft.world.WorldServer server) {
            for (Object value : server.playerEntities) {
                if (value instanceof EntityPlayerMP player && server.getPlayerManager()
                    .isPlayerWatchingChunk(player, x >> 4, z >> 4)) {
                    sendArcaneLockState(player, world.provider.dimensionId, x, y, z, locked);
                }
            }
        }
    }

    public static void broadcastArcaneLockPulse(World world, int x, int y, int z) {
        if (world instanceof net.minecraft.world.WorldServer server) {
            for (Object value : server.playerEntities) {
                if (value instanceof EntityPlayerMP player && server.getPlayerManager()
                    .isPlayerWatchingChunk(player, x >> 4, z >> 4)) {
                    sendArcaneLockPulse(player, world.provider.dimensionId, x, y, z);
                }
            }
        }
    }

    public static void broadcastArcaneLockTransition(World world, int x, int y, int z, boolean locked) {
        if (world instanceof net.minecraft.world.WorldServer server) {
            for (Object value : server.playerEntities) {
                if (value instanceof EntityPlayerMP player && server.getPlayerManager()
                    .isPlayerWatchingChunk(player, x >> 4, z >> 4)) {
                    CHANNEL
                        .sendTo(new PacketArcaneLockState(world.provider.dimensionId, x, y, z, locked ? 3 : 4), player);
                }
            }
        }
    }

    public static void sendMobileArcaneLockState(EntityPlayerMP player, Entity entity) {
        if (player == null || entity == null || entity.worldObj == null) return;
        CHANNEL.sendTo(
            new PacketMobileArcaneLock(
                entity.worldObj.provider.dimensionId,
                entity.getEntityId(),
                entity.getUniqueID(),
                industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.isLocked(entity)
                    ? industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_STATE_LOCKED
                    : industries.angelic.uraltezauber.common.protection.MobileArcaneLocks.ACTION_STATE_UNLOCKED),
            player);
    }

    public static void broadcastMobileArcaneLockAction(World world, Entity entity, int action) {
        if (!(world instanceof net.minecraft.world.WorldServer server) || entity == null) return;
        PacketMobileArcaneLock packet = new PacketMobileArcaneLock(
            world.provider.dimensionId,
            entity.getEntityId(),
            entity.getUniqueID(),
            action);
        // Entity spawn packets in 1.7 do not carry UUIDs, so send lock updates to every player in
        // the dimension; clients discard updates until the tracked entity exists. StartTracking
        // supplies the authoritative snapshot when that happens.
        for (Object value : server.playerEntities)
            if (value instanceof EntityPlayerMP player && player.dimension == world.provider.dimensionId)
                CHANNEL.sendTo(packet, player);
    }

    public static void sendPossessionState(EntityPlayerMP player, int body) {
        CHANNEL
            .sendToDimension(new PacketPossessionState(player.dimension, player.getEntityId(), body), player.dimension);
    }

    public static void sendPossessionStateTo(EntityPlayerMP observer, int player, int body) {
        CHANNEL.sendTo(new PacketPossessionState(observer.dimension, player, body), observer);
    }

    public static void sendPossessionInput(float forward, float strafe, float yaw, float pitch, int flags,
        int sequence) {
        CHANNEL.sendToServer(new PacketPossessionInput(forward, strafe, yaw, pitch, flags, sequence));
    }

    public static void sendPossessionMotion(EntityPlayerMP player, net.minecraft.entity.EntityLiving body, int sequence,
        industries.angelic.uraltezauber.common.spell.PossessionMovement.State state) {
        CHANNEL.sendTo(new PacketPossessionMotion(body, sequence, state), player);
    }

    public static void sendTimeDilation(World world, java.util.Map<Integer, Integer> intervals) {
        CHANNEL.sendToDimension(
            new PacketTimeDilation(world.provider.dimensionId, world.getTotalWorldTime(), intervals),
            world.provider.dimensionId);
    }

    public static void sendContainmentAnchor(net.minecraft.entity.player.EntityPlayerMP player,
        net.minecraft.util.Vec3 anchor) {
        CHANNEL
            .sendTo(new PacketContainmentAnchor(player.dimension, anchor.xCoord, anchor.yCoord, anchor.zCoord), player);
    }

    public static void sendChargeState(EntityPlayer player, int ticks, double speed) {
        if (player.worldObj.isRemote) return;
        CHANNEL.sendToAllAround(
            new PacketChargeState(player.getEntityId(), ticks, speed),
            new NetworkRegistry.TargetPoint(player.dimension, player.posX, player.posY, player.posZ, 64));
    }

    public static void requestHeldWandCast(CastingHand hand) {
        CHANNEL.sendToServer(new PacketCastHeldWand(NetworkProtocol.VERSION, hand));
    }

    public static void requestHeldWandCast(CastingHand hand, float strafe) {
        CHANNEL.sendToServer(new PacketCastHeldWand(NetworkProtocol.VERSION, hand, strafe));
    }

    public static void requestHeldWandCycle(CastingHand hand, int direction) {
        if (Math.abs(direction) != 1) {
            throw new IllegalArgumentException("Cycle direction must be -1 or 1");
        }
        CHANNEL.sendToServer(new PacketCycleHeldWand(NetworkProtocol.VERSION, hand, direction));
    }

    public static void sendSpellRayEffect(ResourceLocation effectId, SpellRayTrace trace, EntityLivingBase caster,
        int dimension) {
        sendRay(new PacketSpellRayEffect(effectId, trace, caster), trace, dimension);
    }

    /** An instant ray has no held cast session to look up. */
    public static void sendSpellRayEffect(ResourceLocation effectId, SpellRayTrace trace, SpellCastContext context) {
        float scale = SpellCasting.rayScale(context.getChannelNotch());
        sendRay(
            new PacketSpellRayEffect(effectId, trace, context.getCaster(), scale),
            trace,
            context.getWorld().provider.dimensionId);
    }

    /** The mark vanishes immediately and the hit may kill its target. Send both endpoints with the strike. */
    public static void sendSigilStrike(ResourceLocation id, EntitySigil sigil, EntityLivingBase target) {
        SpellRayTrace strike = sigil.strikeTo(target);
        float scale = (float) Math.max(1, Math.min(3, sigil.getEffectRadius()));
        sendRay(new PacketSpellRayEffect(id, strike, null, scale), strike, sigil.worldObj.provider.dimensionId);
    }

    /** Links run between victims. Supplying a caster would pull their start back to the wand. */
    public static void sendChainLink(SpellRayTrace trace, SpellCastContext context) {
        float scale = context.getProfile()
            .getDefinition()
            .getId()
            .equals(SpellIds.LIGHTNING_WEB) ? SpellCasting.rayScale(context.getCaster(), SpellIds.LIGHTNING_WEB)
                : SpellCasting.rayScale(context.getChannelNotch());
        sendRay(
            new PacketSpellRayEffect(SpellIds.CHAIN_LIGHTNING, trace, null, 1 + .6F * (scale - 1)),
            trace,
            context.getWorld().provider.dimensionId);
    }

    private static void sendRay(PacketSpellRayEffect packet, SpellRayTrace trace, int dimension) {
        net.minecraft.util.Vec3 origin = trace.getOrigin();
        net.minecraft.util.Vec3 direction = trace.getDirection();
        double midpoint = trace.getDistance() / 2;
        CHANNEL.sendToAllAround(
            packet,
            new NetworkRegistry.TargetPoint(
                dimension,
                origin.xCoord + direction.xCoord * midpoint,
                origin.yCoord + direction.yCoord * midpoint,
                origin.zCoord + direction.zCoord * midpoint,
                Math.max(32, trace.getDistance() + 16)));
    }

    public static void sendSpellRayEffect(ResourceLocation effectId, SpellRayTrace trace, int dimension) {
        sendSpellRayEffect(effectId, trace, null, dimension);
    }

    public static void sendSpellEntityEffect(ResourceLocation effectId, EntityLivingBase entity) {
        sendSpellEntityEffect(effectId, entity, entity.posX, entity.posY, entity.posZ);
    }

    public static void sendSpellEntityEffect(ResourceLocation effectId, EntityLivingBase entity,
        SpellCastContext context) {
        sendSpellEntityEffect(
            effectId,
            entity,
            entity.posX,
            entity.posY,
            entity.posZ,
            SpellCasting.rayScale(context.getChannelNotch()));
    }

    public static void sendSpellEntityEffect(ResourceLocation effectId, Entity entity, double x, double y, double z) {
        sendSpellEntityEffect(effectId, entity, x, y, z, 1);
    }

    private static void sendSpellEntityEffect(ResourceLocation effectId, Entity entity, double x, double y, double z,
        float scale) {
        if (entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        CHANNEL.sendToAllAround(
            new PacketSpellEntityEffect(effectId, entity.getEntityId(), x, y, z, scale),
            new NetworkRegistry.TargetPoint(entity.worldObj.provider.dimensionId, x, y, z, 32));
    }

    public static void sendSpellEntityEffectAt(ResourceLocation effectId, double x, double y, double z, int dimension) {
        sendSpellEntityEffectAt(effectId, 0, x, y, z, dimension);
    }

    /** An effect at a point which also concerns an entity, such as a forcefield struck there. */
    public static void sendSpellEntityEffectAt(ResourceLocation effectId, int entityId, double x, double y, double z,
        int dimension) {
        CHANNEL.sendToAllAround(
            new PacketSpellEntityEffect(effectId, entityId, x, y, z),
            new NetworkRegistry.TargetPoint(dimension, x, y, z, 32));
    }

    public static void sendSpellAreaEffect(ResourceLocation effectId, World world, double x, double y, double z,
        double radius) {
        if (world == null || world.isRemote
            || !Double.isFinite(radius)
            || radius < 0
            || radius > PacketSpellAreaEffect.MAX_RADIUS) {
            return;
        }
        CHANNEL.sendToAllAround(
            new PacketSpellAreaEffect(effectId, x, y, z, radius),
            new NetworkRegistry.TargetPoint(world.provider.dimensionId, x, y, z, Math.max(32, radius + 16)));
    }

    public static void sendSpellAreaEffectTo(EntityPlayerMP player, ResourceLocation effectId, double x, double y,
        double z, double radius) {
        CHANNEL.sendTo(new PacketSpellAreaEffect(effectId, x, y, z, radius), player);
    }

    /**
     * How many cues and status messages this thread has sent, so that a cast that told its caster why it failed is not
     * told again in the generic words.
     */
    private static final ThreadLocal<int[]> TOLD = ThreadLocal.withInitial(() -> new int[1]);

    /** How many cues and status messages this thread has sent so far; compare two readings. */
    public static int told() {
        return TOLD.get()[0];
    }

    /** Tells the player's HUD that a channelled cast was refused, and for what it lacked. */
    public static void sendCastCue(EntityPlayerMP player, PacketCastCue.Cue cue) {
        if (player != null && cue != null) {
            CHANNEL.sendTo(new PacketCastCue(cue), player);
            TOLD.get()[0]++;
        }
    }

    public static void sendStatusMessage(EntityPlayerMP player, String translationKey) {
        if (player != null && translationKey != null) {
            CHANNEL.sendTo(new PacketStatusMessage(translationKey), player);
            TOLD.get()[0]++;
        }
    }

    public static void sendBombEffect(ResourceLocation effectId, Entity entity, float blastMultiplier) {
        sendBombEffect(effectId, entity, blastMultiplier, java.util.Collections.emptyList());
    }

    public static void sendBombEffect(ResourceLocation effectId, Entity entity, float blastMultiplier,
        java.util.List<Integer> secondaryTargetIds) {
        sendBombEffectAt(effectId, entity, entity.posX, entity.posY, entity.posZ, blastMultiplier, secondaryTargetIds);
    }

    public static void sendBombEffectAt(ResourceLocation effectId, Entity entity, double x, double y, double z,
        float blastMultiplier, java.util.List<Integer> secondaryTargetIds) {
        if (entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        CHANNEL.sendToAllAround(
            new PacketBombEffect(effectId, x, y, z, blastMultiplier, secondaryTargetIds),
            new NetworkRegistry.TargetPoint(entity.worldObj.provider.dimensionId, x, y, z, 64));
    }

    public static void sendContinuousCastState(EntityLivingBase caster, ResourceLocation spellId, boolean casting) {
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return;
        }
        CHANNEL.sendToDimension(
            new PacketContinuousCastState(caster.getEntityId(), spellId, casting),
            caster.worldObj.provider.dimensionId);
    }

    public static void sendPositionalContinuousCastState(UUID sessionId, ResourceLocation spellId, double x, double y,
        double z, int dimension, boolean casting) {
        CHANNEL.sendToAllAround(
            new PacketPositionalContinuousCastState(sessionId, spellId, x, y, z, casting),
            new NetworkRegistry.TargetPoint(dimension, x, y, z, 96));
    }

    public static void sendWandUseState(EntityPlayerMP caster, ResourceLocation spellId, int chargeTicks,
        boolean active) {
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return;
        }
        CHANNEL.sendTo(new PacketWandUseState(spellId, chargeTicks, active), caster);
    }

    public static void sendTransportationEffect(TransportationDestination destination, int dismountEntityId) {
        CHANNEL
            .sendToDimension(new PacketTransportationEffect(destination, dismountEntityId), destination.getDimension());
    }

    public static void sendClairvoyancePath(EntityPlayerMP player, ClairvoyancePath path, int durationTicks) {
        if (player == null || path == null || player.worldObj == null || player.worldObj.isRemote) {
            return;
        }
        CHANNEL.sendTo(new PacketClairvoyancePath(path, durationTicks), player);
    }

    public static void syncFrozenEntity(EntityLivingBase entity) {
        if (entity == null || entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        CHANNEL.sendToDimension(new PacketFrozenEntityState(entity), entity.worldObj.provider.dimensionId);
    }

    public static void syncFrozenEntityTo(EntityLivingBase entity, EntityPlayerMP player) {
        if (entity == null || player == null || entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        CHANNEL.sendTo(new PacketFrozenEntityState(entity), player);
    }

    public static void syncPlayerData(EntityPlayer player) {
        syncPlayerData(player, false);
    }

    public static void syncPlayerData(EntityPlayer player, boolean awakening) {
        if (!(player instanceof EntityPlayerMP) || player.worldObj == null || player.worldObj.isRemote) {
            return;
        }
        PlayerSpellData data = PlayerSpellData.get(player);
        if (data != null) {
            PacketPlayerSpellData packet = new PacketPlayerSpellData(data);
            // This cue belongs to the cast, never to a login, respawn or dimension sync.
            if (awakening) packet.getData()
                .setBoolean("awakeningCue", true);
            CHANNEL.sendTo(packet, (EntityPlayerMP) player);
        }
    }

    public static void syncSpellGlyphData(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP serverPlayer) || player.worldObj == null || player.worldObj.isRemote) {
            return;
        }
        CHANNEL.sendTo(new PacketSpellGlyphData(SpellGlyphData.get(player.worldObj)), serverPlayer);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP player) {
            CHANNEL.sendTo(
                new PacketServerHello(
                    NetworkProtocol.VERSION,
                    SpellDataManager.current()
                        .getHash()),
                player);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        for (int index = 0; index < MAX_SERVER_TASKS_PER_TICK; index++) {
            Runnable task = SERVER_TASKS.poll();
            if (task == null) {
                return;
            }
            task.run();
        }
    }

    static void enqueueServerTask(Runnable task) {
        if (!SERVER_TASKS.offer(task)) {
            UralteZauber.debug("Dropped a server network task because the bounded queue is full");
        }
    }

    private UralteZauberNetwork() {}
}
