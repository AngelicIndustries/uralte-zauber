package org.fentanylsolutions.uraltezauber.mixininterfaces;

import java.util.Map;
import java.util.UUID;

import org.fentanylsolutions.uraltezauber.common.casting.ContinuousSpellSession;

/**
 * Internal storage attached to vanilla chunks for ChunkAPI serialization.
 */
public interface IContinuousSpellSessionChunk {

    Map<UUID, ContinuousSpellSession> uraltezauber$getContinuousSpellSessions();
}
