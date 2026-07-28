package org.fentanylsolutions.uraltezauber.api.spell;

public enum SpellAvailability {

    BOOK("book"),
    SCROLL("scroll"),
    WANDS("wands"),
    NPCS("npcs"),
    DISPENSERS("dispensers"),
    COMMANDS("commands"),
    TREASURE("treasure"),
    TRADES("trades"),
    LOOTING("looting");

    private final String serializedName;

    SpellAvailability(String serializedName) {
        this.serializedName = serializedName;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public static SpellAvailability fromSerializedName(String name) {
        for (SpellAvailability availability : values()) {
            if (availability.serializedName.equals(name)) {
                return availability;
            }
        }
        throw new IllegalArgumentException("Unknown spell availability: " + name);
    }
}
