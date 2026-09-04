package org.fentanylsolutions.uraltezauber.common.statue;

/** Material applied to the preserved base skin of a living entity in statue stasis. */
public enum StatueMaterial {

    NONE(0),
    ICE(1),
    STONE(2);

    private final int networkId;

    StatueMaterial(int networkId) {
        this.networkId = networkId;
    }

    public int networkId() {
        return networkId;
    }

    public static StatueMaterial fromNetworkId(int networkId) {
        for (StatueMaterial material : values()) {
            if (material.networkId == networkId) {
                return material;
            }
        }
        return NONE;
    }
}
