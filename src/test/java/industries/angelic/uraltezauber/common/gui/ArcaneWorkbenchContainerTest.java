package industries.angelic.uraltezauber.common.gui;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import net.minecraft.item.ItemStack;

import org.junit.Test;

import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;

public class ArcaneWorkbenchContainerTest {

    @Test
    public void oldSocketsRemainExtractableButAcceptNoWandBooks() {
        TileEntityArcaneWorkbench table = new TileEntityArcaneWorkbench();
        table.setInventorySlotContents(TileEntityArcaneWorkbench.WAND_SLOT, new ItemStack(ModItems.NOVICE_WAND));
        ItemStack book = new ItemStack(ModItems.SPELL_BOOK);
        for (int slot = 0; slot < TileEntityArcaneWorkbench.BOOK_SLOT_COUNT; slot++) {
            table.setInventorySlotContents(slot, book);
            assertSame(
                book,
                table.getItemHandler()
                    .extractItem(slot, 1, false));
            assertSame(
                book,
                table.getItemHandler()
                    .insertItem(slot, book, false));
            assertNull(table.getStackInSlot(slot));
        }
    }

    @Test
    public void blankScrollRetainsOneBookSocket() {
        TileEntityArcaneWorkbench table = new TileEntityArcaneWorkbench();
        table.setInventorySlotContents(TileEntityArcaneWorkbench.CENTER_SLOT, new ItemStack(ModItems.BLANK_SCROLL));
        ItemStack book = new ItemStack(ModItems.SPELL_BOOK);
        assertNull(
            table.getItemHandler()
                .insertItem(0, book, false));
        assertSame(
            book,
            table.getItemHandler()
                .insertItem(1, book, false));
    }
}
