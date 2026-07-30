package org.fentanylsolutions.uraltezauber.api.spell.casting;

import java.util.Objects;
import java.util.UUID;

/**
 * Result of attempting to begin a finite positional continuous cast.
 */
public final class ContinuousSpellSessionStart {

    private final SpellCastResult result;
    private final UUID sessionId;

    private ContinuousSpellSessionStart(SpellCastResult result, UUID sessionId) {
        this.result = Objects.requireNonNull(result, "result");
        this.sessionId = sessionId;
        if (result.isSuccess() != (sessionId != null)) {
            throw new IllegalArgumentException(
                "Successful session starts require an ID, and failures must not have one");
        }
    }

    public static ContinuousSpellSessionStart success(UUID sessionId) {
        return new ContinuousSpellSessionStart(SpellCastResult.SUCCESS, Objects.requireNonNull(sessionId, "sessionId"));
    }

    public static ContinuousSpellSessionStart failure(SpellCastResult result) {
        Objects.requireNonNull(result, "result");
        if (result.isSuccess()) {
            throw new IllegalArgumentException("Use success() for a successful session start");
        }
        return new ContinuousSpellSessionStart(result, null);
    }

    public SpellCastResult getResult() {
        return result;
    }

    public UUID getSessionId() {
        return sessionId;
    }
}
