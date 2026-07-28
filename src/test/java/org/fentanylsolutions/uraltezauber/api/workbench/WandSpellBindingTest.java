package org.fentanylsolutions.uraltezauber.api.workbench;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.workbench.WandBindingResult.Status;
import org.junit.Test;

public class WandSpellBindingTest {

    private static final int CAPACITY = 700;
    private static final int SLOT_COUNT = 3;
    private static final ResourceLocation NOVICE = id("novice");
    private static final ResourceLocation SECOND = id("second");
    private static final ResourceLocation APPRENTICE = id("apprentice");
    private static final ResourceLocation BOOK_DISABLED = id("book_disabled");
    private static final ResourceLocation WAND_DISABLED = id("wand_disabled");
    private static final ResourceLocation UNKNOWN = id("unknown");

    private static final TestWandItem WAND = new TestWandItem();
    private static final TestSpellBookItem BOOK = new TestSpellBookItem();

    @Test
    public void validBooksBindBySlotWithoutBeingConsumed() {
        ItemStack wand = wand();
        WandData.setMana(wand, CAPACITY, SLOT_COUNT, 321);
        ItemStack firstBook = book(NOVICE);
        ItemStack thirdBook = book(SECOND);
        List<ItemStack> books = Arrays.asList(firstBook, null, thirdBook);

        WandBindingResult result = WandSpellBinding.apply(wand, books, snapshot());

        assertTrue(result.isSuccess());
        assertEquals(Status.SUCCESS, result.getStatus());
        assertEquals(2, result.getChangedSlots());
        assertEquals(Arrays.asList(NOVICE, WandData.EMPTY_SPELL, SECOND), WandData.getSpells(wand, SLOT_COUNT));
        assertEquals(321, WandData.getMana(wand, CAPACITY));
        assertEquals(1, firstBook.stackSize);
        assertEquals(1, thirdBook.stackSize);
    }

    @Test
    public void emptyBookSlotsPreserveExistingBindings() {
        ItemStack wand = wand();
        WandData.setSpell(wand, CAPACITY, SLOT_COUNT, 1, SECOND);

        WandBindingResult result = WandSpellBinding.apply(wand, Arrays.asList(book(NOVICE), null, null), snapshot());

        assertEquals(Status.SUCCESS, result.getStatus());
        assertEquals(Arrays.asList(NOVICE, SECOND, WandData.EMPTY_SPELL), WandData.getSpells(wand, SLOT_COUNT));
    }

    @Test
    public void invalidLaterBookLeavesTheEntireWandUntouched() {
        ItemStack wand = wand();
        ItemStack before = wand.copy();

        WandBindingResult result = WandSpellBinding
            .apply(wand, Arrays.asList(book(NOVICE), book(APPRENTICE), null), snapshot());

        assertEquals(Status.TIER_TOO_LOW, result.getStatus());
        assertEquals(1, result.getSlot());
        assertEquals(APPRENTICE, result.getSpellId());
        assertTrue(ItemStack.areItemStacksEqual(before, wand));
    }

    @Test
    public void availabilityAndRegistryFailuresAreSpecificAndAtomic() {
        assertFailure(Status.BOOK_DISABLED, book(BOOK_DISABLED));
        assertFailure(Status.WAND_DISABLED, book(WAND_DISABLED));
        assertFailure(Status.UNKNOWN_SPELL, book(UNKNOWN));
        assertFailure(Status.INVALID_BOOK, new ItemStack(new Item()));
        assertFailure(Status.INVALID_BOOK, new ItemStack(BOOK));
    }

    @Test
    public void slotCountAndWandContractsAreValidated() {
        ItemStack wand = wand();

        assertEquals(
            Status.SLOT_COUNT_MISMATCH,
            WandSpellBinding.apply(wand, Arrays.asList(book(NOVICE)), snapshot())
                .getStatus());
        assertEquals(
            Status.INVALID_WAND,
            WandSpellBinding.apply(new ItemStack(new Item()), Arrays.asList(null, null, null), snapshot())
                .getStatus());
        assertEquals(
            Status.INVALID_WAND,
            WandSpellBinding.clear(new ItemStack(new Item()))
                .getStatus());
    }

    @Test
    public void identicalBindingIsReportedWithoutWriting() {
        ItemStack wand = wand();

        WandBindingResult result = WandSpellBinding
            .apply(wand, Arrays.asList(book(WandData.DEFAULT_SPELL), null, null), snapshot());

        assertEquals(Status.NO_CHANGES, result.getStatus());
        assertFalse(result.isSuccess());
        assertNull(wand.getTagCompound());
    }

    @Test
    public void clearRemovesEveryBindingAndNormalizesSelection() {
        ItemStack wand = wand();
        WandData.setSpell(wand, CAPACITY, SLOT_COUNT, 1, SECOND);
        WandData.selectSpell(wand, CAPACITY, SLOT_COUNT, 1);

        WandBindingResult result = WandSpellBinding.clear(wand);

        assertEquals(Status.SUCCESS, result.getStatus());
        assertEquals(2, result.getChangedSlots());
        assertEquals(
            Arrays.asList(WandData.EMPTY_SPELL, WandData.EMPTY_SPELL, WandData.EMPTY_SPELL),
            WandData.getSpells(wand, SLOT_COUNT));
        assertEquals(0, WandData.getSelectedSlot(wand, SLOT_COUNT));
        assertEquals(
            Status.NO_CHANGES,
            WandSpellBinding.clear(wand)
                .getStatus());
    }

    private static void assertFailure(Status expected, ItemStack failingBook) {
        ItemStack wand = wand();
        ItemStack before = wand.copy();

        WandBindingResult result = WandSpellBinding
            .apply(wand, Arrays.asList(book(NOVICE), failingBook, null), snapshot());

        assertEquals(expected, result.getStatus());
        assertEquals(1, result.getSlot());
        assertTrue(ItemStack.areItemStacksEqual(before, wand));
    }

    private static ItemStack wand() {
        return new ItemStack(WAND);
    }

    private static ItemStack book(ResourceLocation spellId) {
        ItemStack stack = new ItemStack(BOOK);
        BOOK.setSpellId(stack, spellId);
        return stack;
    }

    private static SpellSnapshot snapshot() {
        return SpellSnapshot.create(
            Arrays.asList(
                definition(WandData.DEFAULT_SPELL, SpellTier.NOVICE, true, true),
                definition(NOVICE, SpellTier.NOVICE, true, true),
                definition(SECOND, SpellTier.NOVICE, true, true),
                definition(APPRENTICE, SpellTier.APPRENTICE, true, true),
                definition(BOOK_DISABLED, SpellTier.NOVICE, false, true),
                definition(WAND_DISABLED, SpellTier.NOVICE, true, false)));
    }

    private static SpellDefinition definition(ResourceLocation spellId, SpellTier tier, boolean bookEnabled,
        boolean wandEnabled) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        availability.put(SpellAvailability.BOOK, bookEnabled);
        availability.put(SpellAvailability.WANDS, wandEnabled);
        return new SpellDefinition(
            spellId,
            spellId,
            availability,
            tier,
            SpellElement.MAGIC,
            SpellType.UTILITY,
            0,
            0,
            0,
            SpellProperties.empty());
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation("test", path);
    }

    private static final class TestWandItem extends Item implements WandItem {

        @Override
        public int getManaCapacity(ItemStack stack) {
            return CAPACITY;
        }

        @Override
        public int getSpellSlotCount(ItemStack stack) {
            return SLOT_COUNT;
        }

        @Override
        public SpellTier getTier(ItemStack stack) {
            return SpellTier.NOVICE;
        }
    }

    private static final class TestSpellBookItem extends Item implements SpellBookItem {

        private static final String SPELL_KEY = "spell";

        @Override
        public ResourceLocation getSpellId(ItemStack stack) {
            if (!stack.hasTagCompound() || !stack.getTagCompound()
                .hasKey(SPELL_KEY)) {
                return null;
            }
            return new ResourceLocation(
                stack.getTagCompound()
                    .getString(SPELL_KEY));
        }

        private void setSpellId(ItemStack stack, ResourceLocation spellId) {
            if (!stack.hasTagCompound()) {
                stack.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
            }
            stack.getTagCompound()
                .setString(SPELL_KEY, spellId.toString());
        }
    }
}
