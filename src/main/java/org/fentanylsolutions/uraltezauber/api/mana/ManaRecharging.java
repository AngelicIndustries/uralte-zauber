package org.fentanylsolutions.uraltezauber.api.mana;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.workbench.WandRechargeResult;
import org.fentanylsolutions.uraltezauber.api.workbench.WandRechargeResult.Status;

/** Shared crystal transfer rules. Retains the original recharge result type for API compatibility. */
public final class ManaRecharging {

    public static WandRechargeResult recharge(ItemStack target, ItemStack sourceStack) {
        if (target == null || target.stackSize != 1
            || !(target.getItem() instanceof ManaStorageItem storage)
            || storage.getManaCapacity(target) <= 0) return WandRechargeResult.failure(Status.INVALID_WAND);
        if (sourceStack == null || sourceStack.stackSize <= 0
            || !(sourceStack.getItem() instanceof ManaSourceItem source))
            return WandRechargeResult.failure(Status.INVALID_SOURCE);
        int manaPerItem = source.getManaValue(sourceStack);
        if (manaPerItem <= 0) return WandRechargeResult.failure(Status.INVALID_SOURCE);
        int capacity = storage.getManaCapacity(target);
        int current = Math.max(0, Math.min(capacity, storage.getMana(target)));
        int missing = capacity - current;
        if (missing == 0) return WandRechargeResult.failure(Status.ALREADY_FULL);
        int needed = (int) (((long) missing + manaPerItem - 1L) / manaPerItem);
        int consumed = Math.min(sourceStack.stackSize, needed);
        int restored = (int) Math.min(missing, (long) consumed * manaPerItem);
        storage.setMana(target, current + restored);
        sourceStack.stackSize -= consumed;
        return WandRechargeResult.success(restored, consumed);
    }

    private ManaRecharging() {}
}
