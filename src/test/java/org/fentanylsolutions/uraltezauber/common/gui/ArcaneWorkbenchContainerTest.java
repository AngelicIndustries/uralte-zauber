package org.fentanylsolutions.uraltezauber.common.gui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.util.Arrays;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.slot.SlotGroup;

public class ArcaneWorkbenchContainerTest {

    @Test
    public void shiftClickedBooksPreferEmptySpellSlots() {
        int previousSlots = GameplayConfig.baseWandSpellSlots;
        GameplayConfig.baseWandSpellSlots = 5;
        try {
            TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
            ItemStack wandStack = new ItemStack(ModItems.NOVICE_WAND);
            WandItem wand = (WandItem) wandStack.getItem();
            ResourceLocation secondSpell = new ResourceLocation("uraltezauber", "heal");
            WandData.setSpells(
                wandStack,
                wand.getManaCapacity(wandStack),
                wand.getSpellSlotCount(wandStack),
                Arrays.asList(
                    WandData.DEFAULT_SPELL,
                    WandData.EMPTY_SPELL,
                    secondSpell,
                    WandData.EMPTY_SPELL,
                    WandData.EMPTY_SPELL));
            workbench.setInventorySlotContents(TileEntityArcaneWorkbench.WAND_SLOT, wandStack);

            assertEquals(Arrays.asList(1, 3, 4, 0, 2), ArcaneWorkbenchContainer.preferredBookSlotOrder(workbench));
        } finally {
            GameplayConfig.baseWandSpellSlots = previousSlots;
        }
    }

    @Test
    public void nonWandWorkbenchItemsUseDefaultMuiRouting() {
        TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
        workbench.setInventorySlotContents(TileEntityArcaneWorkbench.CENTER_SLOT, new ItemStack(ModItems.BLANK_SCROLL));

        assertEquals(
            0,
            ArcaneWorkbenchContainer.preferredBookSlotOrder(workbench)
                .size());
    }

    @Test
    public void quickMoveUsesEmptySpellSlotWithoutLoadingLegacyMuiClasses() {
        int previousSlots = GameplayConfig.baseWandSpellSlots;
        GameplayConfig.baseWandSpellSlots = 3;
        try {
            TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
            ItemStack wandStack = new ItemStack(ModItems.NOVICE_WAND);
            workbench.setInventorySlotContents(TileEntityArcaneWorkbench.WAND_SLOT, wandStack);
            ArcaneWorkbenchContainer container = new ArcaneWorkbenchContainer(workbench);
            SlotGroup bookGroup = new SlotGroup(ArcaneWorkbenchGui.BOOK_GROUP, 3, 20, true);
            for (int slot = 0; slot < 3; slot++) {
                container.registerSlot(
                    "arcane_workbench",
                    new ModularSlot(workbench.getItemHandler(), slot).slotGroup(bookGroup));
            }
            TileEntityArcaneWorkbench sourceInventory = new TileEntityArcaneWorkbench();
            ModularSlot sourceSlot = new ModularSlot(sourceInventory.getItemHandler(), 0);
            ItemStack book = new ItemStack(ModItems.SPELL_BOOK);

            assertSame(book, container.transferItem(sourceSlot, book));
            assertEquals(0, book.stackSize);
            assertNull(workbench.getStackInSlot(0));
            assertSame(
                ModItems.SPELL_BOOK,
                workbench.getStackInSlot(1)
                    .getItem());
            assertNull(workbench.getStackInSlot(2));
        } finally {
            GameplayConfig.baseWandSpellSlots = previousSlots;
        }
    }
}
