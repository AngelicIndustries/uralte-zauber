package org.fentanylsolutions.uraltezauber.common.gui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class ArcaneWorkbenchItemHandlerTest {

    @Test
    public void insertsOnlyValidInputsWithoutMutatingCallerStacks() {
        int previousSlots = GameplayConfig.baseWandSpellSlots;
        GameplayConfig.baseWandSpellSlots = 5;
        try {
            TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
            ArcaneWorkbenchItemHandler handler = workbench.getItemHandler();
            ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);

            assertNull(handler.insertItem(TileEntityArcaneWorkbench.WAND_SLOT, wand, false));
            assertNotSame(wand, handler.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT));
            assertEquals(1, wand.stackSize);

            ItemStack books = new ItemStack(ModItems.SPELL_BOOK, 3);
            ItemStack remainder = handler.insertItem(0, books, false);
            assertEquals(2, remainder.stackSize);
            assertEquals(3, books.stackSize);
            assertEquals(1, handler.getStackInSlot(0).stackSize);
            assertSame(books, handler.insertItem(TileEntityArcaneWorkbench.CRYSTAL_SLOT, books, false));
            assertNull(handler.getStackInSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT));

            ItemStack crystals = new ItemStack(ModItems.MAGIC_CRYSTAL, 3);
            assertNull(handler.insertItem(TileEntityArcaneWorkbench.CRYSTAL_SLOT, crystals, false));
            assertEquals(3, handler.getStackInSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT).stackSize);
            assertEquals(3, crystals.stackSize);
        } finally {
            GameplayConfig.baseWandSpellSlots = previousSlots;
        }
    }

    @Test
    public void simulationsDoNotChangeContentsAndReservedContentsRemainExtractable() {
        TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
        ArcaneWorkbenchItemHandler handler = workbench.getItemHandler();
        ItemStack legacyContent = new ItemStack(ModItems.SPELL_BOOK);
        workbench.setInventorySlotContents(TileEntityArcaneWorkbench.UPGRADE_SLOT, legacyContent);

        ItemStack simulated = handler.extractItem(TileEntityArcaneWorkbench.UPGRADE_SLOT, 1, true);
        assertNotSame(legacyContent, simulated);
        assertSame(legacyContent, handler.getStackInSlot(TileEntityArcaneWorkbench.UPGRADE_SLOT));

        ItemStack extracted = handler.extractItem(TileEntityArcaneWorkbench.UPGRADE_SLOT, 1, false);
        assertSame(legacyContent, extracted);
        assertNull(handler.getStackInSlot(TileEntityArcaneWorkbench.UPGRADE_SLOT));

        ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
        assertNull(handler.insertItem(TileEntityArcaneWorkbench.WAND_SLOT, wand, true));
        assertNull(handler.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT));
        assertFalse(handler.isItemValid(TileEntityArcaneWorkbench.CRYSTAL_SLOT, wand));
    }
}
