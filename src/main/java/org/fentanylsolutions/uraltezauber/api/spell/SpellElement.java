package org.fentanylsolutions.uraltezauber.api.spell;

public enum SpellElement {

    MAGIC("magic"),
    FIRE("fire"),
    ICE("ice"),
    LIGHTNING("lightning"),
    NECROMANCY("necromancy"),
    EARTH("earth"),
    SORCERY("sorcery"),
    HEALING("healing");

    private final String serializedName;

    SpellElement(String serializedName) {
        this.serializedName = serializedName;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public static SpellElement fromSerializedName(String name) {
        for (SpellElement element : values()) {
            if (element.serializedName.equals(name)) {
                return element;
            }
        }
        throw new IllegalArgumentException("Unknown spell element: " + name);
    }
}
