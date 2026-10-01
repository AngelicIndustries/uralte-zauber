package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.junit.Test;

public class ConjureArmourBehaviorTest {

    @Test
    public void fillsOnlyEmptySlotsAndKeepsAbsoluteExpiry() {
        InventoryPlayer inventory = new InventoryPlayer(null);
        ItemStack existing = new ItemStack(new Item());
        inventory.armorInventory[2] = existing;
        assertTrue(ConjureArmourBehavior.fillEmptySlots(inventory, 100, 1800));
        assertSame(existing, inventory.armorInventory[2]);
        assertSame(ModItems.SPECTRAL_BOOTS, inventory.armorInventory[0].getItem());
        assertSame(ModItems.SPECTRAL_LEGGINGS, inventory.armorInventory[1].getItem());
        assertSame(ModItems.SPECTRAL_HELMET, inventory.armorInventory[3].getItem());
        assertTrue(ConjuredItemData.hasExpired(inventory.armorInventory[0], 1900, 1800));
        assertFalse(ConjureArmourBehavior.fillEmptySlots(inventory, 200, 1800));
        assertTrue(ConjuredItemData.hasExpired(inventory.armorInventory[0], 1900, 1800));
    }

    @Test
    public void neverDuplicatesUnequippedOrCursorPieces() {
        InventoryPlayer inventory = new InventoryPlayer(null);
        inventory.mainInventory[0] = new ItemStack(ModItems.SPECTRAL_HELMET);
        inventory.setItemStack(new ItemStack(ModItems.SPECTRAL_BOOTS));
        assertTrue(ConjureArmourBehavior.fillEmptySlots(inventory, 100, 1800));
        assertNull(inventory.armorInventory[0]);
        assertNull(inventory.armorInventory[3]);
        assertNotNull(inventory.armorInventory[1]);
        assertNotNull(inventory.armorInventory[2]);
    }

    @Test
    public void invalidDurationDoesNotChangeInventory() {
        InventoryPlayer inventory = new InventoryPlayer(null);
        assertFalse(ConjureArmourBehavior.fillEmptySlots(inventory, 100, 0));
        for (ItemStack stack : inventory.armorInventory) assertNull(stack);
    }
}
