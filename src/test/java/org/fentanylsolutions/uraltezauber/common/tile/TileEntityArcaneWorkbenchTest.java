package org.fentanylsolutions.uraltezauber.common.tile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.workbench.WandBindingResult.Status;
import org.fentanylsolutions.uraltezauber.api.workbench.WandSpecialUpgradeResult;
import org.fentanylsolutions.uraltezauber.api.workbench.WandTierUpgradeResult;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class TileEntityArcaneWorkbenchTest {

    private static final Item TEST_ITEM = new Item();

    static {
        TileEntity.addMapping(TileEntityArcaneWorkbench.class, "uraltezauber_test:arcane_workbench");
    }

    @Test
    public void exposesStablePhysicalSlotLayoutAndLimits() {
        TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();

        assertEquals(11, workbench.getSizeInventory());
        assertEquals(1, workbench.getSlotLimit(TileEntityArcaneWorkbench.FIRST_BOOK_SLOT));
        assertEquals(64, workbench.getSlotLimit(TileEntityArcaneWorkbench.CRYSTAL_SLOT));
        assertEquals(64, workbench.getSlotLimit(TileEntityArcaneWorkbench.WAND_SLOT));
        assertEquals(1, workbench.getSlotLimit(TileEntityArcaneWorkbench.UPGRADE_SLOT));
    }

    @Test
    public void validatesImplementedInputsWithoutAcceptingReservedInputs() {
        int previousSlots = GameplayConfig.baseWandSpellSlots;
        GameplayConfig.baseWandSpellSlots = 5;
        try {
            TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
            ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
            ItemStack book = new ItemStack(ModItems.SPELL_BOOK);
            ItemStack blankScrolls = new ItemStack(ModItems.BLANK_SCROLL, 4);

            assertTrue(workbench.isItemValidForSlot(TileEntityArcaneWorkbench.WAND_SLOT, wand));
            assertFalse(workbench.isItemValidForSlot(0, book));
            workbench.setInventorySlotContents(TileEntityArcaneWorkbench.WAND_SLOT, wand);
            assertTrue(workbench.isItemValidForSlot(4, book));
            assertFalse(workbench.isItemValidForSlot(5, book));
            assertFalse(workbench.isItemValidForSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT, book));
            assertTrue(
                workbench
                    .isItemValidForSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT, new ItemStack(ModItems.CRYSTAL_SHARD)));
            assertTrue(
                workbench
                    .isItemValidForSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT, new ItemStack(ModItems.MAGIC_CRYSTAL)));
            assertTrue(
                workbench
                    .isItemValidForSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT, new ItemStack(ModItems.GRAND_CRYSTAL)));
            assertFalse(workbench.isItemValidForSlot(TileEntityArcaneWorkbench.UPGRADE_SLOT, book));
            assertTrue(
                workbench.isItemValidForSlot(
                    TileEntityArcaneWorkbench.UPGRADE_SLOT,
                    ModItems.ARCANE_TOME.createStack(SpellTier.APPRENTICE)));
            assertTrue(
                workbench.isItemValidForSlot(
                    TileEntityArcaneWorkbench.UPGRADE_SLOT,
                    new ItemStack(ModItems.STORAGE_UPGRADE)));
            assertTrue(workbench.isItemValidForSlot(TileEntityArcaneWorkbench.CENTER_SLOT, blankScrolls));
            workbench.setInventorySlotContents(TileEntityArcaneWorkbench.CENTER_SLOT, blankScrolls);
            assertTrue(workbench.isItemValidForSlot(0, book));
            assertFalse(workbench.isItemValidForSlot(1, book));
            assertFalse(
                workbench.isItemValidForSlot(
                    TileEntityArcaneWorkbench.CENTER_SLOT,
                    ModItems.SPELL_SCROLL
                        .createStack(new net.minecraft.util.ResourceLocation("uraltezauber", "magic_missile"))));
        } finally {
            GameplayConfig.baseWandSpellSlots = previousSlots;
        }
    }

    @Test
    public void nbtPersistenceIsSparseAndClampsSlotLimits() {
        TileEntityArcaneWorkbench original = new TileEntityArcaneWorkbench();
        original.setInventorySlotContents(0, new ItemStack(TEST_ITEM, 7));
        original.setInventorySlotContents(TileEntityArcaneWorkbench.CRYSTAL_SLOT, new ItemStack(TEST_ITEM, 33));
        original.setInventorySlotContents(TileEntityArcaneWorkbench.WAND_SLOT, new ItemStack(TEST_ITEM, 4));

        NBTTagCompound compound = new NBTTagCompound();
        original.writeToNBT(compound);
        NBTTagList items = compound.getTagList("Items", 10);

        assertEquals(3, items.tagCount());
        assertEquals(1, findSlot(items, 0).getByte("Count"));
        assertEquals(33, findSlot(items, TileEntityArcaneWorkbench.CRYSTAL_SLOT).getByte("Count"));
        assertEquals(4, findSlot(items, TileEntityArcaneWorkbench.WAND_SLOT).getByte("Count"));
    }

    @Test
    public void malformedNbtSlotIndicesAreIgnored() {
        NBTTagCompound compound = new NBTTagCompound();
        NBTTagList items = new NBTTagList();
        NBTTagCompound invalidItem = new NBTTagCompound();
        invalidItem.setByte("Slot", (byte) 127);
        new ItemStack(TEST_ITEM).writeToNBT(invalidItem);
        items.appendTag(invalidItem);
        compound.setTag("Items", items);

        TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
        workbench.readFromNBT(compound);

        for (int slot = 0; slot < workbench.getSizeInventory(); slot++) {
            assertNull(workbench.getStackInSlot(slot));
        }
    }

    @Test
    public void emptyInventoryDoesNotWriteAnItemsList() {
        NBTTagCompound compound = new NBTTagCompound();

        new TileEntityArcaneWorkbench().writeToNBT(compound);

        assertFalse(compound.hasKey("Items"));
    }

    @Test
    public void descriptionPacketIncludesVisibleInventory() {
        TileEntityArcaneWorkbench server = new TileEntityArcaneWorkbench();
        server.setInventorySlotContents(TileEntityArcaneWorkbench.WAND_SLOT, new ItemStack(TEST_ITEM));

        S35PacketUpdateTileEntity packet = (S35PacketUpdateTileEntity) server.getDescriptionPacket();
        NBTTagList items = packet.func_148857_g()
            .getTagList("Items", 10);

        assertEquals(1, items.tagCount());
        assertEquals(
            TileEntityArcaneWorkbench.WAND_SLOT,
            items.getCompoundTagAt(0)
                .getByte("Slot") & 255);
    }

    @Test
    public void bindingCannotRunWithoutAnAuthoritativeWorld() {
        TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
        workbench.setInventorySlotContents(TileEntityArcaneWorkbench.WAND_SLOT, new ItemStack(ModItems.NOVICE_WAND));

        assertEquals(
            Status.WRONG_SIDE,
            workbench.applySpellBooks(null)
                .getStatus());
        assertEquals(
            Status.WRONG_SIDE,
            workbench.clearWand(null)
                .getStatus());
        assertEquals(
            WandTierUpgradeResult.Status.WRONG_SIDE,
            workbench.upgradeWand(null)
                .getStatus());
        assertEquals(
            WandSpecialUpgradeResult.Status.WRONG_SIDE,
            workbench.applySpecialUpgrade(null)
                .getStatus());
    }

    private static NBTTagCompound findSlot(NBTTagList items, int slot) {
        for (int index = 0; index < items.tagCount(); index++) {
            NBTTagCompound item = items.getCompoundTagAt(index);
            if ((item.getByte("Slot") & 255) == slot) {
                return item;
            }
        }
        throw new AssertionError("Missing slot " + slot);
    }
}
