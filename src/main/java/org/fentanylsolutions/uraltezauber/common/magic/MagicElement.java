package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Locale;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;

/**
 * The elements of the new magic, laid out on a globe. Four sit on the ring, each opposite its rival and beside two
 * allies: Eldorn (fire and lightning) against Quell (water and ice), Wald (nature) against Raum (space, time and the
 * fabric of reality). Lys (light, the catch-all) and Nebel (dark, forbidden to players) sit on the axis through it,
 * opposed only to each other. Spells still carry the older {@link SpellElement}, which {@link #of} maps here.
 */
public enum MagicElement {

    ELDORN("eldorn", 0),
    WALD("wald", 1),
    QUELL("quell", 2),
    RAUM("raum", 3),
    LYS("lys", -1),
    NEBEL("nebel", -1);

    private static final int RING = 4;
    private final String serializedName;
    /** Where on the ring it sits, a quarter turn apart; -1 off the ring. */
    private final int ringIndex;

    MagicElement(String serializedName, int ringIndex) {
        this.serializedName = serializedName;
        this.ringIndex = ringIndex;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public String getTranslationKey() {
        return "uraltezauber.magic_element." + serializedName;
    }

    public boolean onRing() {
        return ringIndex >= 0;
    }

    /** Whether players may grow in it; Nebel is a power for evil wizards and their like. */
    public boolean playable() {
        return this != NEBEL;
    }

    /** The ring direction's x and z, for an element on the ring. */
    double ringX() {
        return onRing() ? Math.cos(ringIndex * 2 * Math.PI / RING) : 0;
    }

    double ringZ() {
        return onRing() ? Math.sin(ringIndex * 2 * Math.PI / RING) : 0;
    }

    /** The magic element a spell of this older element belongs to. */
    public static MagicElement of(SpellElement element) {
        if (element == null) return LYS;
        return switch (element) {
            case FIRE, LIGHTNING -> ELDORN;
            case ICE -> QUELL;
            case EARTH -> WALD;
            case SORCERY -> RAUM;
            case NECROMANCY -> NEBEL;
            case MAGIC, HEALING -> LYS;
        };
    }

    /** By its name, or null. */
    public static MagicElement fromName(String name) {
        String key = name.trim()
            .toLowerCase(Locale.ROOT);
        for (MagicElement element : values()) if (element.serializedName.equals(key)) return element;
        return null;
    }
}
