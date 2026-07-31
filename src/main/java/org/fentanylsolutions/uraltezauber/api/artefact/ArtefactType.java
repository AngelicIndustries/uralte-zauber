package org.fentanylsolutions.uraltezauber.api.artefact;

import baubles.api.BaubleType;
import baubles.api.expanded.BaubleExpandedSlots;

/**
 * Official Wizardry artefact families and their active stacking limits.
 */
public enum ArtefactType {

    RING(BaubleExpandedSlots.ringType, BaubleType.RING, 2),
    AMULET(BaubleExpandedSlots.amuletType, BaubleType.AMULET, 1),
    CHARM(BaubleExpandedSlots.charmType, BaubleType.UNIVERSAL, 1);

    private final String baubleSlotType;
    private final BaubleType legacyBaubleType;
    private final int maximumActive;

    ArtefactType(String baubleSlotType, BaubleType legacyBaubleType, int maximumActive) {
        this.baubleSlotType = baubleSlotType;
        this.legacyBaubleType = legacyBaubleType;
        this.maximumActive = maximumActive;
    }

    public String getBaubleSlotType() {
        return baubleSlotType;
    }

    public BaubleType getLegacyBaubleType() {
        return legacyBaubleType;
    }

    public int getMaximumActive() {
        return maximumActive;
    }
}
