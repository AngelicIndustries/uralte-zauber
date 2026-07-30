package org.fentanylsolutions.uraltezauber.common.casting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.mixininterfaces.IContinuousSpellSessionChunk;
import org.junit.Test;

public class ContinuousSpellSessionDataManagerTest {

    private static final String ROOT_KEY = "uraltezauber:continuous_spell_sessions";

    @Test
    public void emptyChunksOmitUralteZauberData() {
        TestChunk chunk = new TestChunk(new TestWorld(), 2, -3);
        NBTTagCompound level = new NBTTagCompound();

        ContinuousSpellSessionDataManager.INSTANCE.writeChunkToNBT(chunk, level);

        assertFalse(level.hasKey(ROOT_KEY));
    }

    @Test
    public void roundTripsSessionsThroughChunkData() {
        TestWorld world = new TestWorld();
        TestChunk source = new TestChunk(world, 2, -3);
        ContinuousSpellSession session = session();
        source.uraltezauber$getContinuousSpellSessions()
            .put(session.getId(), session);
        NBTTagCompound level = new NBTTagCompound();

        ContinuousSpellSessionDataManager.INSTANCE.writeChunkToNBT(source, level);
        TestChunk restored = new TestChunk(world, 2, -3);
        ContinuousSpellSessionDataManager.INSTANCE.readChunkFromNBT(restored, level);

        assertTrue(level.hasKey(ROOT_KEY, 10));
        assertEquals(
            1,
            restored.uraltezauber$getContinuousSpellSessions()
                .size());
        ContinuousSpellSession restoredSession = restored.uraltezauber$getContinuousSpellSessions()
            .get(session.getId());
        assertEquals(session.getOwnerId(), restoredSession.getOwnerId());
        assertEquals(session.getSpellId(), restoredSession.getSpellId());
        assertEquals(session.getDurationTicks(), restoredSession.getDurationTicks());
    }

    @Test
    public void cloneDeliberatelyClearsRuntimeSessions() {
        TestWorld world = new TestWorld();
        TestChunk source = new TestChunk(world, 0, 0);
        TestChunk target = new TestChunk(world, 1, 0);
        ContinuousSpellSession session = session();
        source.uraltezauber$getContinuousSpellSessions()
            .put(session.getId(), session);
        target.uraltezauber$getContinuousSpellSessions()
            .put(session.getId(), session);

        ContinuousSpellSessionDataManager.INSTANCE.cloneChunk(source, target);

        assertTrue(
            target.uraltezauber$getContinuousSpellSessions()
                .isEmpty());
        assertEquals(
            1,
            source.uraltezauber$getContinuousSpellSessions()
                .size());
    }

    private static ContinuousSpellSession session() {
        return new ContinuousSpellSession(
            UUID.randomUUID(),
            UUID.randomUUID(),
            SpellIds.FLAME_RAY,
            SpellCastSource.COMMAND,
            33.5,
            70,
            -41.5,
            1,
            0,
            0,
            ForgeDirection.EAST,
            1200,
            4,
            SpellModifiers.empty());
    }

    private static final class TestChunk extends Chunk implements IContinuousSpellSessionChunk {

        private final Map<UUID, ContinuousSpellSession> sessions = new LinkedHashMap<>();

        private TestChunk(World world, int x, int z) {
            super(world, x, z);
        }

        @Override
        public Map<UUID, ContinuousSpellSession> uraltezauber$getContinuousSpellSessions() {
            return sessions;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "continuous-session-test",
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
