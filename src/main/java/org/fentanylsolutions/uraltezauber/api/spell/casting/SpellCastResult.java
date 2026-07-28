package org.fentanylsolutions.uraltezauber.api.spell.casting;

public enum SpellCastResult {

    SUCCESS(true, "success"),
    WRONG_SIDE(false, "wrong_side"),
    UNKNOWN_SPELL(false, "unknown_spell"),
    SOURCE_DISABLED(false, "source_disabled"),
    ON_COOLDOWN(false, "on_cooldown"),
    UNREGISTERED_BEHAVIOR(false, "unregistered_behavior"),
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
}
