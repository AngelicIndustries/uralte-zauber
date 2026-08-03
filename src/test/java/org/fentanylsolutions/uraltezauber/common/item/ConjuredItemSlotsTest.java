package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

public class ConjuredItemSlotsTest {

    @Test
    public void confinesConjuredItemsToPlayerInventory() {
        ItemStack sword = new ItemStack(new ItemSpectralSword());

        assertTrue(ConjuredItemSlots.canInsert(sword, new InventoryPlayer(null)));
        assertFalse(ConjuredItemSlots.canInsert(sword, new InventoryBasic("chest", false, 9)));
        assertTrue(ConjuredItemSlots.canInsert(new ItemStack(new Item()), new InventoryBasic("chest", false, 9)));
        assertTrue(ConjuredItemSlots.canInsert(null, new InventoryBasic("chest", false, 9)));
    }
}
