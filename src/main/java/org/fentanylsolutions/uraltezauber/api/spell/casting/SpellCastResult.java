package org.fentanylsolutions.uraltezauber.api.spell.casting;

public enum SpellCastResult {

    SUCCESS(true, "success"),
    FORFEIT(false, "forfeit"),
    CANCELED(false, "canceled"),
    WRONG_SIDE(false, "wrong_side"),
    INVALID_CASTING_ITEM(false, "invalid_casting_item"),
    NO_SPELL(false, "no_spell"),
    UNKNOWN_SPELL(false, "unknown_spell"),
    SOURCE_DISABLED(false, "source_disabled"),
    TIER_TOO_LOW(false, "tier_too_low"),
    INSUFFICIENT_MANA(false, "insufficient_mana"),
    /** The caster's reserve holds less mana than the spell, shaped as it is, needs. */
    INSUFFICIENT_RESERVE(false, "insufficient_reserve"),
    /** The spell, shaped as it is, needs more mana a tick than the caster's outflux lets out. */
    INSUFFICIENT_OUTFLUX(false, "insufficient_outflux"),
    /**
     * The spell, shaped as it is, needed more mana a tick than the wand conducts: it never formed, its mana was lost,
     * and the wand choked or combusted.
     */
    CONDUCTIVITY_EXCEEDED(false, "conductivity_exceeded"),
    ON_COOLDOWN(false, "on_cooldown"),
    UNREGISTERED_BEHAVIOR(false, "unregistered_behavior"),
    UNSUPPORTED_ORIGIN(false, "unsupported_origin"),
    INVALID_DURATION(false, "invalid_duration"),
    CHUNK_UNLOADED(false, "chunk_unloaded"),
    SESSION_LIMIT(false, "session_limit"),
    FAILED(false, "failed");

    private final boolean success;
    private final String serializedName;

    SpellCastResult(boolean success, String serializedName) {
        this.success = success;
        this.serializedName = serializedName;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public boolean shouldNotifyPlayer() {
        return !success && this != FORFEIT && this != CANCELED;
    }
}
