package org.fentanylsolutions.uraltezauber.api.workbench;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.mana.ManaSourceItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.workbench.WandRechargeResult.Status;

/**
 * Server-authoritative, reusable wand recharging rules.
 */
public final class WandRecharging {

    public static WandRechargeResult recharge(ItemStack wandStack, ItemStack sourceStack) {
        if (wandStack == null || !(wandStack.getItem() instanceof WandItem wand)) {
            return WandRechargeResult.failure(Status.INVALID_WAND);
        }
        int capacity = wand.getManaCapacity(wandStack);
        int spellSlots = wand.getSpellSlotCount(wandStack);
        if (capacity <= 0 || spellSlots <= 0) {
            return WandRechargeResult.failure(Status.INVALID_WAND);
        }
        if (sourceStack == null || sourceStack.stackSize <= 0
            || !(sourceStack.getItem() instanceof ManaSourceItem source)) {
            return WandRechargeResult.failure(Status.INVALID_SOURCE);
        }
        int manaPerItem = source.getManaValue(sourceStack);
        if (manaPerItem <= 0) {
            return WandRechargeResult.failure(Status.INVALID_SOURCE);
        }

        int currentMana = WandData.getMana(wandStack, capacity);
        int missingMana = capacity - currentMana;
        if (missingMana <= 0) {
            return WandRechargeResult.failure(Status.ALREADY_FULL);
        }

        int neededItems = (int) Math.min(Integer.MAX_VALUE, ((long) missingMana + manaPerItem - 1L) / manaPerItem);
        int consumedItems = Math.min(sourceStack.stackSize, neededItems);
        int restoredMana = (int) Math.min(missingMana, (long) consumedItems * manaPerItem);

        WandData.setMana(wandStack, capacity, spellSlots, currentMana + restoredMana);
        sourceStack.stackSize -= consumedItems;
        return WandRechargeResult.success(restoredMana, consumedItems);
    }

    private WandRecharging() {}
}
