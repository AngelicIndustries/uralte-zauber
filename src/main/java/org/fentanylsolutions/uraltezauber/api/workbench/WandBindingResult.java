package org.fentanylsolutions.uraltezauber.api.workbench;

import net.minecraft.util.ResourceLocation;

/**
 * Result of an atomic wand spell-binding operation.
 */
public final class WandBindingResult {

    public enum Status {

        SUCCESS,
        NO_CHANGES,
        INVALID_WAND,
        SLOT_COUNT_MISMATCH,
        INVALID_BOOK,
        UNKNOWN_SPELL,
        BOOK_DISABLED,
        WAND_DISABLED,
        TIER_TOO_LOW,
        WRONG_SIDE,
        ACCESS_DENIED
    }

    private final Status status;
    private final int slot;
    private final ResourceLocation spellId;
    private final int changedSlots;

    private WandBindingResult(Status status, int slot, ResourceLocation spellId, int changedSlots) {
        this.status = status;
        this.slot = slot;
        this.spellId = spellId;
        this.changedSlots = changedSlots;
    }

    public static WandBindingResult success(int changedSlots) {
        if (changedSlots <= 0) {
            throw new IllegalArgumentException("A successful binding must change at least one slot");
        }
        return new WandBindingResult(Status.SUCCESS, -1, null, changedSlots);
    }

    public static WandBindingResult noChanges() {
        return new WandBindingResult(Status.NO_CHANGES, -1, null, 0);
    }

    public static WandBindingResult failure(Status status, int slot, ResourceLocation spellId) {
        if (status == Status.SUCCESS || status == Status.NO_CHANGES) {
            throw new IllegalArgumentException("A failure result requires a failure status");
        }
        return new WandBindingResult(status, slot, spellId, 0);
    }

    public Status getStatus() {
        return status;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    public int getSlot() {
        return slot;
    }

    public ResourceLocation getSpellId() {
        return spellId;
    }

    public int getChangedSlots() {
        return changedSlots;
    }
}
