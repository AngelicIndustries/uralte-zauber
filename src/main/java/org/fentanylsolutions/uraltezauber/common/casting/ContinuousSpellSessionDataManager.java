package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.chunk.Chunk;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.mixininterfaces.IContinuousSpellSessionChunk;

import com.falsepattern.chunk.api.DataManager;

/**
 * ChunkAPI serializer for finite positional continuous casts.
 */
public final class ContinuousSpellSessionDataManager implements DataManager.ChunkDataManager {

    public static final ContinuousSpellSessionDataManager INSTANCE = new ContinuousSpellSessionDataManager();

    private static final String ROOT_KEY = UralteZauber.MODID + ":continuous_spell_sessions";
    private static final int SCHEMA_VERSION = 1;

    @Override
    public String domain() {
        return UralteZauber.MODID;
    }

    @Override
    public String id() {
        return "continuous_spell_sessions";
    }

    @Override
    public String version() {
        return Integer.toString(SCHEMA_VERSION);
    }

    @Override
    public String newInstallDescription() {
        return null;
    }

    @Override
    public String uninstallMessage() {
        return "This world contains Uralte Zauber continuous spell-session data.";
    }

    @Override
    public String versionChangeMessage(String priorVersion) {
        return null;
    }

    /**
     * Raw access lets empty chunks omit our tag completely.
     */
    @Override
    public boolean chunkPrivilegedAccess() {
        return true;
    }

    @Override
    public void writeChunkToNBT(Chunk chunk, NBTTagCompound levelTag) {
        Map<UUID, ContinuousSpellSession> sessions = sessions(chunk);
        if (sessions.isEmpty()) {
            levelTag.removeTag(ROOT_KEY);
            return;
        }

        NBTTagCompound root = new NBTTagCompound();
        root.setInteger("schema", SCHEMA_VERSION);
        NBTTagList sessionTags = new NBTTagList();
        for (ContinuousSpellSession session : new ArrayList<>(sessions.values())) {
            sessionTags.appendTag(session.toNBT());
        }
        root.setTag("sessions", sessionTags);
        levelTag.setTag(ROOT_KEY, root);
    }

    @Override
    public void readChunkFromNBT(Chunk chunk, NBTTagCompound levelTag) {
        Map<UUID, ContinuousSpellSession> sessions = sessions(chunk);
        sessions.clear();
        if (levelTag == null || !levelTag.hasKey(ROOT_KEY, 10)) {
            return;
        }

        NBTTagCompound root = levelTag.getCompoundTag(ROOT_KEY);
        int schema = root.getInteger("schema");
        if (schema != SCHEMA_VERSION) {
            UralteZauber.LOG.error(
                "Ignored continuous spell sessions in chunk {}, {} because schema {} is unsupported",
                chunk.xPosition,
                chunk.zPosition,
                schema);
            return;
        }

        NBTTagList sessionTags = root.getTagList("sessions", 10);
        int count = Math.min(sessionTags.tagCount(), ContinuousSpellSessions.MAX_SESSIONS_PER_CHUNK);
        for (int index = 0; index < count; index++) {
            try {
                ContinuousSpellSession session = ContinuousSpellSession.fromNBT(sessionTags.getCompoundTagAt(index));
                if (sessions.containsKey(session.getId())) {
                    UralteZauber.LOG.warn(
                        "Ignored duplicate continuous spell session {} in chunk {}, {}",
                        session.getId(),
                        chunk.xPosition,
                        chunk.zPosition);
                    continue;
                }
                sessions.put(session.getId(), session);
            } catch (RuntimeException exception) {
                UralteZauber.LOG.error(
                    "Ignored malformed continuous spell session in chunk {}, {}",
                    chunk.xPosition,
                    chunk.zPosition,
                    exception);
            }
        }
        if (sessionTags.tagCount() > count) {
            UralteZauber.LOG.error(
                "Ignored {} excess continuous spell sessions in chunk {}, {}",
                sessionTags.tagCount() - count,
                chunk.xPosition,
                chunk.zPosition);
        }
    }

    @Override
    public void cloneChunk(Chunk from, Chunk to) {
        // Runtime spell casts must not be duplicated by chunk-copy utilities.
        sessions(to).clear();
    }

    static Map<UUID, ContinuousSpellSession> sessions(Chunk chunk) {
        if (!(chunk instanceof IContinuousSpellSessionChunk carrier)) {
            throw new IllegalStateException("Continuous spell chunk mixin was not applied");
        }
        return carrier.uraltezauber$getContinuousSpellSessions();
    }

    private ContinuousSpellSessionDataManager() {}
}
