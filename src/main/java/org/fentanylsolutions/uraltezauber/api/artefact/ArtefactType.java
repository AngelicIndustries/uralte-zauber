package org.fentanylsolutions.uraltezauber.api.artefact;

import baubles.api.BaubleType;
import baubles.api.expanded.BaubleExpandedSlots;

/**
 * Official Wizardry artefact families and the Baubles slots they are worn in. Every equipped artefact is active, in as
 * many slots of its kind as Baubles Expanded gives the player.
 */
public enum ArtefactType {

    RING(BaubleExpandedSlots.ringType, BaubleType.RING),
    AMULET(BaubleExpandedSlots.amuletType, BaubleType.AMULET),
    CHARM(BaubleExpandedSlots.charmType, BaubleType.UNIVERSAL);

    private final String baubleSlotType;
    private final BaubleType legacyBaubleType;

    ArtefactType(String baubleSlotType, BaubleType legacyBaubleType) {
        this.baubleSlotType = baubleSlotType;
        this.legacyBaubleType = legacyBaubleType;
    }

    public String getBaubleSlotType() {
        return baubleSlotType;
    }

    public BaubleType getLegacyBaubleType() {
        return legacyBaubleType;
    }
}
