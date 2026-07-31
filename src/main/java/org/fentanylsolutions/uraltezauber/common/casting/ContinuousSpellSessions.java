package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellSessionStart;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

import com.falsepattern.chunk.api.DataRegistry;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Chunk-scoped lifecycle for finite position-based continuous casts.
 */
public final class ContinuousSpellSessions {

    public static final ContinuousSpellSessions INSTANCE = new ContinuousSpellSessions();

    public static final int MAX_DURATION_TICKS = 20_000_000;
    public static final int MAX_SESSIONS_PER_CHUNK = 64;
    private static final int STATE_REFRESH_INTERVAL = 40;

    private final Map<World, Set<Chunk>> activeChunks = new IdentityHashMap<>();
    private boolean initialized;

    public static void init() {
        if (INSTANCE.initialized) {
            throw new IllegalStateException("Continuous spell sessions are already initialized");
        }
        INSTANCE.initialized = true;
        DataRegistry.registerDataManager(ContinuousSpellSessionDataManager.INSTANCE, 0);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    /**
     * Starts a finite positional continuous cast and performs its first tick
     * exactly once.
     */
    public static ContinuousSpellSessionStart start(SpellCastOrigin origin, ResourceLocation spellId,
        SpellCastSource source, SpellModifiers modifiers, int durationTicks) {
        return start(origin, spellId, source, modifiers, durationTicks, null);
    }

    static ContinuousSpellSessionStart startDispenser(SpellCastOrigin origin, ResourceLocation spellId,
        SpellModifiers modifiers, int durationTicks, int dispenserX, int dispenserY, int dispenserZ) {
        return start(
            origin,
            spellId,
            SpellCastSource.DISPENSER,
            modifiers,
            durationTicks,
            new int[] { dispenserX, dispenserY, dispenserZ });
    }

    private static ContinuousSpellSessionStart start(SpellCastOrigin origin, ResourceLocation spellId,
        SpellCastSource source, SpellModifiers modifiers, int durationTicks, int[] dispenserAnchor) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(spellId, "spellId");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(modifiers, "modifiers");
        if (origin.hasCaster()) {
            throw new IllegalArgumentException("Continuous spell sessions require a positional origin");
        }
        if (source == SpellCastSource.WAND || source == SpellCastSource.SCROLL || source == SpellCastSource.NPC) {
            throw new IllegalArgumentException("Held-item and NPC sources cannot create positional sessions");
        }
        if (durationTicks <= 0 || durationTicks > MAX_DURATION_TICKS) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.INVALID_DURATION);
        }

        World world = origin.getWorld();
        Chunk chunk = dispenserAnchor == null ? loadedOriginChunk(origin)
            : loadedChunk(world, dispenserAnchor[0], dispenserAnchor[2]);
        if (chunk == null) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.CHUNK_UNLOADED);
        }
        Map<UUID, ContinuousSpellSession> sessions = ContinuousSpellSessionDataManager.sessions(chunk);
        if (sessions.size() >= MAX_SESSIONS_PER_CHUNK) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.SESSION_LIMIT);
        }
        if (dispenserAnchor != null && sessions.values()
            .stream()
            .anyMatch(
                session -> session.hasDispenserAnchor() && session.getDispenserX() == dispenserAnchor[0]
                    && session.getDispenserY() == dispenserAnchor[1]
                    && session.getDispenserZ() == dispenserAnchor[2])) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.FAILED);
        }

        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.UNKNOWN_SPELL);
        }
        SpellCastEvent.Pre pre = new SpellCastEvent.Pre(source, definition, origin, modifiers);
        if (MinecraftForge.EVENT_BUS.post(pre)) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.CANCELED);
        }
        if (!source.isEnabledFor(definition)) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.SOURCE_DISABLED);
        }
        SpellBehavior registered = SpellCasting.behaviors()
            .get(definition.getBehaviorId());
        if (!(registered instanceof ContinuousSpellBehavior behavior)) {
            return ContinuousSpellSessionStart
                .failure(registered == null ? SpellCastResult.UNREGISTERED_BEHAVIOR : SpellCastResult.FAILED);
        }
        if (!behavior.supportsCast(origin, source)) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.UNSUPPORTED_ORIGIN);
        }

        ContinuousSpellSession session;
        try {
            session = dispenserAnchor == null
                ? ContinuousSpellSession.create(origin, spellId, source, durationTicks, pre.getModifiers())
                : ContinuousSpellSession.createDispenser(
                    origin,
                    spellId,
                    durationTicks,
                    pre.getModifiers(),
                    dispenserAnchor[0],
                    dispenserAnchor[1],
                    dispenserAnchor[2]);
        } catch (IllegalArgumentException exception) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.FAILED);
        }

        ResolvedSpellProfile profile = pre.getProfile();
        boolean succeeded;
        try {
            succeeded = behavior
                .castTick(new ContinuousSpellCastContext(origin, profile, source, session.getCastingTick()));
        } catch (RuntimeException exception) {
            UralteZauber.LOG.error("Continuous spell {} failed during its initial tick", spellId, exception);
            return ContinuousSpellSessionStart.failure(SpellCastResult.FAILED);
        }
        if (!succeeded) {
            return ContinuousSpellSessionStart.failure(SpellCastResult.FAILED);
        }

        session.advance();
        MinecraftForge.EVENT_BUS.post(new SpellCastEvent.Post(source, definition, origin, profile.getModifiers()));
        if (session.getRemainingTicks() == 0) {
            finish(session, world, definition, behavior);
        } else {
            sessions.put(session.getId(), session);
            chunk.setChunkModified();
            INSTANCE.activate(chunk);
            sendState(session, world, true);
        }
        return ContinuousSpellSessionStart.success(session.getId());
    }

    public static boolean stop(World world, UUID sessionId) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(sessionId, "sessionId");
        if (world.isRemote) {
            return false;
        }
        Set<Chunk> chunks = INSTANCE.activeChunks.get(world);
        if (chunks == null) {
            return false;
        }
        for (Chunk chunk : new ArrayList<>(chunks)) {
            Map<UUID, ContinuousSpellSession> sessions = ContinuousSpellSessionDataManager.sessions(chunk);
            ContinuousSpellSession session = sessions.remove(sessionId);
            if (session != null) {
                finishKnownSession(session, world);
                chunk.setChunkModified();
                INSTANCE.deactivateIfEmpty(chunk);
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        if (event.world.isRemote) {
            return;
        }
        Map<UUID, ContinuousSpellSession> sessions = ContinuousSpellSessionDataManager.sessions(event.getChunk());
        if (!sessions.isEmpty()) {
            activate(event.getChunk());
            for (ContinuousSpellSession session : sessions.values()) {
                sendState(session, event.world, true);
            }
        }
    }

    @SubscribeEvent
    public void onChunkUnload(ChunkEvent.Unload event) {
        if (event.world.isRemote) {
            return;
        }
        for (ContinuousSpellSession session : ContinuousSpellSessionDataManager.sessions(event.getChunk())
            .values()) {
            sendState(session, event.world, false);
        }
        deactivate(event.getChunk());
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        activeChunks.remove(event.world);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        Set<Chunk> chunks = activeChunks.get(event.world);
        if (chunks == null || chunks.isEmpty()) {
            return;
        }
        for (Chunk chunk : new ArrayList<>(chunks)) {
            if (!chunk.isChunkLoaded || chunk.worldObj != event.world) {
                deactivate(chunk);
                continue;
            }
            tickChunk(chunk);
        }
    }

    private void tickChunk(Chunk chunk) {
        Map<UUID, ContinuousSpellSession> sessions = ContinuousSpellSessionDataManager.sessions(chunk);
        if (sessions.isEmpty()) {
            deactivate(chunk);
            return;
        }

        boolean changed = false;
        Iterator<ContinuousSpellSession> iterator = sessions.values()
            .iterator();
        while (iterator.hasNext()) {
            ContinuousSpellSession session = iterator.next();
            if (!tick(session, chunk.worldObj)) {
                iterator.remove();
                changed = true;
            } else {
                changed = true;
            }
        }
        if (changed) {
            chunk.setChunkModified();
        }
        if (sessions.isEmpty()) {
            deactivate(chunk);
        }
    }

    private static boolean tick(ContinuousSpellSession session, World world) {
        SpellDefinition definition = SpellDataManager.current()
            .get(session.getSpellId());
        SpellBehavior registered = definition == null ? null
            : SpellCasting.behaviors()
                .get(definition.getBehaviorId());
        if (!(registered instanceof ContinuousSpellBehavior behavior)) {
            UralteZauber.LOG.error(
                "Removed continuous spell session {} because spell {} no longer has a continuous behavior",
                session.getId(),
                session.getSpellId());
            sendState(session, world, false);
            return false;
        }

        SpellCastOrigin origin;
        try {
            origin = session.origin(world);
        } catch (RuntimeException exception) {
            UralteZauber.LOG
                .error("Removed continuous spell session {} because its origin is invalid", session.getId(), exception);
            sendState(session, world, false);
            return false;
        }
        if (!session.getSource()
            .isEnabledFor(definition) || !behavior.supportsCast(origin, session.getSource())) {
            finish(session, world, definition, behavior);
            return false;
        }
        if (session.hasDispenserAnchor()) {
            DispenserCasting.ContinuousSessionState state = DispenserCasting.continuousSessionState(world, session);
            if (state == DispenserCasting.ContinuousSessionState.PAUSED) {
                return true;
            }
            if (state == DispenserCasting.ContinuousSessionState.STOPPED) {
                finish(session, world, definition, behavior);
                return false;
            }
        }

        SpellCastEvent.Tick event = new SpellCastEvent.Tick(
            session.getSource(),
            definition,
            origin,
            session.getModifiers(),
            session.getCastingTick());
        if (MinecraftForge.EVENT_BUS.post(event)) {
            finish(session, world, definition, behavior);
            return false;
        }

        boolean succeeded;
        try {
            succeeded = behavior.castTick(
                new ContinuousSpellCastContext(
                    origin,
                    event.getProfile(),
                    session.getSource(),
                    session.getCastingTick()));
        } catch (RuntimeException exception) {
            UralteZauber.LOG.error(
                "Continuous spell session {} failed while casting {}",
                session.getId(),
                session.getSpellId(),
                exception);
            succeeded = false;
        }
        if (!succeeded) {
            finish(session, world, definition, behavior);
            return false;
        }

        session.advance();
        if (session.getRemainingTicks() == 0) {
            if (session.hasDispenserAnchor() && session.canExtend(DispenserCasting.CONTINUOUS_SCROLL_TICKS)
                && DispenserCasting.consumeRenewalScroll(world, session)
                && session.extend(DispenserCasting.CONTINUOUS_SCROLL_TICKS)) {
                sendState(session, world, true);
                return true;
            }
            finish(session, world, definition, behavior);
            return false;
        }
        if (session.getCastingTick() % STATE_REFRESH_INTERVAL == 0) {
            sendState(session, world, true);
        }
        return true;
    }

    private static void finishKnownSession(ContinuousSpellSession session, World world) {
        SpellDefinition definition = SpellDataManager.current()
            .get(session.getSpellId());
        SpellBehavior registered = definition == null ? null
            : SpellCasting.behaviors()
                .get(definition.getBehaviorId());
        if (registered instanceof ContinuousSpellBehavior behavior) {
            finish(session, world, definition, behavior);
        } else {
            sendState(session, world, false);
        }
    }

    private static void finish(ContinuousSpellSession session, World world, SpellDefinition definition,
        ContinuousSpellBehavior behavior) {
        try {
            SpellCastOrigin origin = session.origin(world);
            MinecraftForge.EVENT_BUS.post(
                new SpellCastEvent.Finish(
                    session.getSource(),
                    definition,
                    origin,
                    session.getModifiers(),
                    session.getCastingTick()));
            behavior.finishCasting(
                new ContinuousSpellCastContext(
                    origin,
                    ResolvedSpellProfile.resolve(definition, session.getModifiers()),
                    session.getSource(),
                    session.getCastingTick()));
        } catch (RuntimeException exception) {
            UralteZauber.LOG.error(
                "Continuous spell session {} failed while finishing {}",
                session.getId(),
                session.getSpellId(),
                exception);
        } finally {
            sendState(session, world, false);
        }
    }

    private static Chunk loadedOriginChunk(SpellCastOrigin origin) {
        int blockX = MathHelper.floor_double(origin.getX());
        int blockZ = MathHelper.floor_double(origin.getZ());
        return loadedChunk(origin.getWorld(), blockX, blockZ);
    }

    private static Chunk loadedChunk(World world, int blockX, int blockZ) {
        int chunkX = blockX >> 4;
        int chunkZ = blockZ >> 4;
        if (!world.getChunkProvider()
            .chunkExists(chunkX, chunkZ)) {
            return null;
        }
        Chunk chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
        return chunk.isChunkLoaded ? chunk : null;
    }

    private static void sendState(ContinuousSpellSession session, World world, boolean casting) {
        UralteZauberNetwork.sendPositionalContinuousCastState(
            session.getId(),
            session.getSpellId(),
            session.getX(),
            session.getY(),
            session.getZ(),
            world.provider.dimensionId,
            casting);
    }

    private void activate(Chunk chunk) {
        activeChunks.computeIfAbsent(chunk.worldObj, ignored -> Collections.newSetFromMap(new IdentityHashMap<>()))
            .add(chunk);
    }

    private void deactivateIfEmpty(Chunk chunk) {
        if (ContinuousSpellSessionDataManager.sessions(chunk)
            .isEmpty()) {
            deactivate(chunk);
        }
    }

    private void deactivate(Chunk chunk) {
        Set<Chunk> chunks = activeChunks.get(chunk.worldObj);
        if (chunks == null) {
            return;
        }
        chunks.remove(chunk);
        if (chunks.isEmpty()) {
            activeChunks.remove(chunk.worldObj);
        }
    }

    private ContinuousSpellSessions() {}
}
