package org.fentanylsolutions.uraltezauber.common.compat.hand;

/** The logical hand which owns a stateful held-item action. */
public enum CastingHand {

    MAIN_HAND(0),
    OFF_HAND(1);

    private final int networkId;

    CastingHand(int networkId) {
        this.networkId = networkId;
    }

    public int getNetworkId() {
        return networkId;
    }

    public static CastingHand fromNetworkId(int networkId) {
        for (CastingHand hand : values()) {
            if (hand.networkId == networkId) {
                return hand;
            }
        }
        return null;
    }
}
