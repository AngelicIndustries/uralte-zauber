package org.fentanylsolutions.uraltezauber.api.spell;

import java.util.Locale;

/** The official player pose used while a held wand is casting a spell. */
public enum SpellCastingAction {

    NONE,
    POINT,
    POINT_UP,
    POINT_DOWN,
    SUMMON,
    THRUST,
    IMBUE,
    GRAPPLE,
    BLOCK;

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static SpellCastingAction fromSerializedName(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Spell casting action cannot be null");
        }
        for (SpellCastingAction action : values()) {
            if (action.getSerializedName()
                .equals(value)) {
                return action;
            }
        }
        throw new IllegalArgumentException("Unknown spell casting action: " + value);
    }
}
