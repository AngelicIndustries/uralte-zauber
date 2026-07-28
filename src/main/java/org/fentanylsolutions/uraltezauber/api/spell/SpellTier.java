package org.fentanylsolutions.uraltezauber.api.spell;

public enum SpellTier {

    NOVICE("novice"),
    APPRENTICE("apprentice"),
    ADVANCED("advanced"),
    MASTER("master");

    private final String serializedName;

    SpellTier(String serializedName) {
        this.serializedName = serializedName;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public static SpellTier fromSerializedName(String name) {
        for (SpellTier tier : values()) {
            if (tier.serializedName.equals(name)) {
                return tier;
            }
        }
        throw new IllegalArgumentException("Unknown spell tier: " + name);
    }
}
