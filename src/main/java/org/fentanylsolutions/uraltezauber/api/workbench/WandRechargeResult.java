package org.fentanylsolutions.uraltezauber.api.workbench;

/**
 * Result of an atomic wand recharge operation.
 */
public final class WandRechargeResult {

    public enum Status {

        SUCCESS,
        ALREADY_FULL,
        INVALID_WAND,
        INVALID_SOURCE,
        WRONG_SIDE,
        ACCESS_DENIED
    }

    private final Status status;
    private final int manaRestored;
    private final int itemsConsumed;

    private WandRechargeResult(Status status, int manaRestored, int itemsConsumed) {
        this.status = status;
        this.manaRestored = manaRestored;
        this.itemsConsumed = itemsConsumed;
    }

    public static WandRechargeResult success(int manaRestored, int itemsConsumed) {
        if (manaRestored <= 0 || itemsConsumed <= 0) {
            throw new IllegalArgumentException("A successful recharge must restore mana and consume an item");
        }
        return new WandRechargeResult(Status.SUCCESS, manaRestored, itemsConsumed);
    }

    public static WandRechargeResult failure(Status status) {
        if (status == Status.SUCCESS) {
            throw new IllegalArgumentException("A failure result requires a failure status");
        }
        return new WandRechargeResult(status, 0, 0);
    }

    public Status getStatus() {
        return status;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    public int getManaRestored() {
        return manaRestored;
    }

    public int getItemsConsumed() {
        return itemsConsumed;
    }
}
