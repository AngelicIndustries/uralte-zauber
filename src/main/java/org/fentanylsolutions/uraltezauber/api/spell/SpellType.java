package org.fentanylsolutions.uraltezauber.api.spell;

public enum SpellType {

    ATTACK("attack"),
    DEFENCE("defence"),
    UTILITY("utility"),
    MINION("minion"),
    BUFF("buff"),
    CONSTRUCT("construct"),
    PROJECTILE("projectile"),
    ALTERATION("alteration");

    private final String serializedName;

    SpellType(String serializedName) {
        this.serializedName = serializedName;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public static SpellType fromSerializedName(String name) {
        for (SpellType type : values()) {
            if (type.serializedName.equals(name)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown spell type: " + name);
    }
}
