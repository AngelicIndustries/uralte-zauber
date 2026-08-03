package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;

/** Central slot policy used by the vanilla slot mixin. */
public final class ConjuredItemSlots {

    public static boolean canInsert(ItemStack stack, IInventory inventory) {
        return !ConjuredItemData.isConjuredItem(stack) || inventory instanceof InventoryPlayer;
    }

    private ConjuredItemSlots() {}
}
