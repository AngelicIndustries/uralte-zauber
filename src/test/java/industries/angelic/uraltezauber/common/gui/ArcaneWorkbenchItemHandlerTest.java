package industries.angelic.uraltezauber.common.gui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import net.minecraft.item.ItemStack;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.common.item.ItemMagicCrystal;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import industries.angelic.uraltezauber.config.GameplayConfig;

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
            assertSame(books, handler.insertItem(0, books, false));
            assertNull(handler.getStackInSlot(0));
            workbench
                .setInventorySlotContents(TileEntityArcaneWorkbench.CENTER_SLOT, new ItemStack(ModItems.BLANK_SCROLL));
            ItemStack remainder = handler.insertItem(0, books, false);
            assertEquals(2, remainder.stackSize);
            assertEquals(3, books.stackSize);
            assertEquals(1, handler.getStackInSlot(0).stackSize);
            assertSame(books, handler.insertItem(TileEntityArcaneWorkbench.CRYSTAL_SLOT, books, false));
            assertNull(handler.getStackInSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT));

            handler.extractItem(0, 1, false);
            workbench.setInventorySlotContents(TileEntityArcaneWorkbench.CENTER_SLOT, wand);
            ItemStack crystals = new ItemStack(ModItems.MAGIC_CRYSTAL, 3);
            assertNull(handler.insertItem(TileEntityArcaneWorkbench.CRYSTAL_SLOT, crystals, false));
            assertEquals(3, handler.getStackInSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT).stackSize);
            assertEquals(3, crystals.stackSize);

            handler.extractItem(TileEntityArcaneWorkbench.CRYSTAL_SLOT, 3, false);
            assertNull(
                handler.insertItem(
                    TileEntityArcaneWorkbench.CRYSTAL_SLOT,
                    ModItems.MAGIC_CRYSTAL.createStack(SpellElement.FIRE),
                    false));
            assertEquals(
                ItemMagicCrystal.metadataFor(SpellElement.FIRE),
                handler.getStackInSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT)
                    .getItemDamage());
            handler.extractItem(TileEntityArcaneWorkbench.CRYSTAL_SLOT, 1, false);
            assertNull(
                handler.insertItem(
                    TileEntityArcaneWorkbench.CRYSTAL_SLOT,
                    new ItemStack(ModItems.CRYSTAL_SHARD, 4),
                    false));
            handler.extractItem(TileEntityArcaneWorkbench.CRYSTAL_SLOT, 4, false);
            assertNull(
                handler.insertItem(
                    TileEntityArcaneWorkbench.CRYSTAL_SLOT,
                    new ItemStack(ModItems.GRAND_CRYSTAL, 2),
                    false));

            ItemStack tome = ModItems.ARCANE_TOME.createStack(SpellTier.APPRENTICE);
            assertNull(handler.insertItem(TileEntityArcaneWorkbench.UPGRADE_SLOT, tome, false));
            assertEquals(1, handler.getStackInSlot(TileEntityArcaneWorkbench.UPGRADE_SLOT).stackSize);
            handler.extractItem(TileEntityArcaneWorkbench.UPGRADE_SLOT, 1, false);
            assertNull(
                handler.insertItem(
                    TileEntityArcaneWorkbench.UPGRADE_SLOT,
                    new ItemStack(ModItems.ATTUNEMENT_UPGRADE),
                    false));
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

    @Test
    public void blankScrollStacksFitTheCentreButBoundScrollsCannotBeInserted() {
        TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
        ArcaneWorkbenchItemHandler handler = workbench.getItemHandler();
        ItemStack blanks = new ItemStack(ModItems.BLANK_SCROLL, 8);

        assertNull(handler.insertItem(TileEntityArcaneWorkbench.CENTER_SLOT, blanks, false));
        assertEquals(8, handler.getStackInSlot(TileEntityArcaneWorkbench.CENTER_SLOT).stackSize);

        handler.extractItem(TileEntityArcaneWorkbench.CENTER_SLOT, 8, false);
        ItemStack bound = ModItems.SPELL_SCROLL
            .createStack(new net.minecraft.util.ResourceLocation("uraltezauber", "magic_missile"));
        assertSame(bound, handler.insertItem(TileEntityArcaneWorkbench.CENTER_SLOT, bound, false));
        assertNull(handler.getStackInSlot(TileEntityArcaneWorkbench.CENTER_SLOT));
    }
}
