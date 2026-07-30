package org.fentanylsolutions.uraltezauber.api.wand;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.junit.Test;

public class WandDataTest {

    private static final int CAPACITY = 700;
    private static final int SLOT_COUNT = 5;
    private static final String STATE_KEY = "uraltezauber:wand";
    private static final ResourceLocation SECOND_SPELL = new ResourceLocation("addon", "second_spell");
    private static final ResourceLocation THIRD_SPELL = new ResourceLocation("addon", "third_spell");

    @Test
    public void untouchedStackHasImplicitDefaultLayoutWithoutNbt() {
        ItemStack stack = stack();
        List<ResourceLocation> spells = WandData.getSpells(stack, SLOT_COUNT);

        assertEquals(CAPACITY, WandData.getMana(stack, CAPACITY));
        assertEquals(WandData.DEFAULT_SPELL, spells.get(0));
        assertEquals(WandData.EMPTY_SPELL, spells.get(1));
        assertEquals(SLOT_COUNT, spells.size());
        assertEquals(1, WandData.getInstalledSpellCount(stack, SLOT_COUNT));
        assertEquals(0, WandData.getSelectedSlot(stack, SLOT_COUNT));
        assertEquals(WandData.DEFAULT_SPELL, WandData.getSelectedSpell(stack, SLOT_COUNT));
        assertEquals(0, WandData.getSelectedCooldown(stack, SLOT_COUNT));
        assertEquals(0, WandData.getSelectedMaximumCooldown(stack, SLOT_COUNT));
        assertNull(stack.getTagCompound());
    }

    @Test
    public void cooldownsBelongToPhysicalSlotsAndStoreTheirInitialMaximum() {
        ItemStack stack = stack();
        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 1, SECOND_SPELL);

        WandData.setCooldown(stack, CAPACITY, SLOT_COUNT, 1, 12);

        assertEquals(0, WandData.getCooldown(stack, SLOT_COUNT, 0));
        assertEquals(12, WandData.getCooldown(stack, SLOT_COUNT, 1));
        assertEquals(12, WandData.getMaximumCooldown(stack, SLOT_COUNT, 1));
        assertEquals(SLOT_COUNT, state(stack).getIntArray("cooldown").length);
        assertEquals(SLOT_COUNT, state(stack).getIntArray("maxCooldown").length);

        WandData.selectSpell(stack, CAPACITY, SLOT_COUNT, 1);
        assertEquals(12, WandData.getSelectedCooldown(stack, SLOT_COUNT));
        assertEquals(12, WandData.getSelectedMaximumCooldown(stack, SLOT_COUNT));
    }

    @Test
    public void cooldownsTickIndependentlyAndFinishedSnapshotsArePruned() {
        ItemStack stack = stack();
        WandData.setCooldown(stack, CAPACITY, SLOT_COUNT, 0, 1);
        WandData.setCooldown(stack, CAPACITY, SLOT_COUNT, 2, 3);

        assertTrue(WandData.decrementCooldowns(stack, CAPACITY, SLOT_COUNT));
        assertEquals(0, WandData.getCooldown(stack, SLOT_COUNT, 0));
        assertEquals(0, WandData.getMaximumCooldown(stack, SLOT_COUNT, 0));
        assertEquals(2, WandData.getCooldown(stack, SLOT_COUNT, 2));
        assertEquals(3, WandData.getMaximumCooldown(stack, SLOT_COUNT, 2));

        assertTrue(WandData.decrementCooldowns(stack, CAPACITY, SLOT_COUNT));
        assertTrue(WandData.decrementCooldowns(stack, CAPACITY, SLOT_COUNT));
        assertFalse(WandData.decrementCooldowns(stack, CAPACITY, SLOT_COUNT));
        assertNull(stack.getTagCompound());
    }

    @Test
    public void rebindingClearsChangedSlotCooldownsWithoutTouchingUnchangedSlots() {
        ItemStack stack = stack();
        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 1, SECOND_SPELL);
        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 2, THIRD_SPELL);
        WandData.setCooldown(stack, CAPACITY, SLOT_COUNT, 1, 8);
        WandData.setCooldown(stack, CAPACITY, SLOT_COUNT, 2, 9);

        WandData.setSpells(
            stack,
            CAPACITY,
            SLOT_COUNT,
            Arrays
                .asList(WandData.DEFAULT_SPELL, THIRD_SPELL, THIRD_SPELL, WandData.EMPTY_SPELL, WandData.EMPTY_SPELL));

        assertEquals(0, WandData.getCooldown(stack, SLOT_COUNT, 1));
        assertEquals(9, WandData.getCooldown(stack, SLOT_COUNT, 2));

        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 2, WandData.EMPTY_SPELL);
        assertEquals(0, WandData.getCooldown(stack, SLOT_COUNT, 2));
    }

    @Test
    public void malformedCooldownArraysAreClampedAndCanonicalized() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound stored = new NBTTagCompound();
        stored.setInteger("v", WandData.DATA_VERSION);
        stored.setIntArray("cooldown", new int[] { -2, 6, 4, 99, 100 });
        stored.setIntArray("maxCooldown", new int[] { 20, 2, 8 });
        root.setTag(STATE_KEY, stored);
        stack.setTagCompound(root);

        assertEquals(0, WandData.getCooldown(stack, SLOT_COUNT, 0));
        assertEquals(6, WandData.getCooldown(stack, SLOT_COUNT, 1));
        assertEquals(6, WandData.getMaximumCooldown(stack, SLOT_COUNT, 1));
        assertEquals(4, WandData.getCooldown(stack, SLOT_COUNT, 2));
        assertEquals(8, WandData.getMaximumCooldown(stack, SLOT_COUNT, 2));

        WandData.sanitize(stack, CAPACITY, 3);
        assertEquals(3, state(stack).getIntArray("cooldown").length);
        assertEquals(3, state(stack).getIntArray("maxCooldown").length);
    }

    @Test
    public void depletedManaIsClampedAndStoredSparsely() {
        ItemStack stack = stack();

        WandData.setMana(stack, CAPACITY, SLOT_COUNT, 450);
        NBTTagCompound state = state(stack);
        assertEquals(WandData.DATA_VERSION, state.getInteger("v"));
        assertEquals(450, state.getInteger("mana"));
        assertFalse(state.hasKey("slots"));
        assertFalse(state.hasKey("selected"));

        WandData.setMana(stack, CAPACITY, SLOT_COUNT, -10);
        assertEquals(0, WandData.getMana(stack, CAPACITY));
        WandData.setMana(stack, CAPACITY, SLOT_COUNT, CAPACITY + 10);
        assertNull(stack.getTagCompound());
    }

    @Test
    public void manaBarUsesWizardryPinkToPurpleGradient() {
        WandItem wand = testWand();
        ItemStack stack = stack();

        assertEquals(WandItem.FULL_MANA_BAR_COLOR, wand.getManaBarColor(stack));
        WandData.setMana(stack, CAPACITY, SLOT_COUNT, 0);
        assertEquals(WandItem.EMPTY_MANA_BAR_COLOR, wand.getManaBarColor(stack));
        WandData.setMana(stack, CAPACITY, SLOT_COUNT, CAPACITY / 2);
        assertEquals(0xc65cf1, wand.getManaBarColor(stack));
    }

    @Test
    public void slotsStoreOnlyDifferencesFromTheDefaultLayout() {
        ItemStack stack = stack();

        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 2, THIRD_SPELL);
        NBTTagList storedSlots = state(stack).getTagList("slots", NBT.TAG_COMPOUND);
        assertEquals(1, storedSlots.tagCount());
        assertEquals(
            2,
            storedSlots.getCompoundTagAt(0)
                .getInteger("i"));
        assertEquals(
            THIRD_SPELL.toString(),
            storedSlots.getCompoundTagAt(0)
                .getString("id"));

        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 2, WandData.EMPTY_SPELL);
        assertNull(stack.getTagCompound());
    }

    @Test
    public void selectionAndCyclingTraverseEveryPhysicalSlotAndWrap() {
        ItemStack stack = stack();
        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 2, THIRD_SPELL);
        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 4, SECOND_SPELL);

        assertTrue(WandData.cycleSelectedSpell(stack, CAPACITY, SLOT_COUNT, 1));
        assertEquals(1, WandData.getSelectedSlot(stack, SLOT_COUNT));
        assertEquals(WandData.EMPTY_SPELL, WandData.getSelectedSpell(stack, SLOT_COUNT));

        assertTrue(WandData.cycleSelectedSpell(stack, CAPACITY, SLOT_COUNT, 1));
        assertEquals(2, WandData.getSelectedSlot(stack, SLOT_COUNT));
        assertEquals(THIRD_SPELL, WandData.getSelectedSpell(stack, SLOT_COUNT));

        assertTrue(WandData.selectSpell(stack, CAPACITY, SLOT_COUNT, 0));
        assertTrue(WandData.cycleSelectedSpell(stack, CAPACITY, SLOT_COUNT, -1));
        assertEquals(4, WandData.getSelectedSlot(stack, SLOT_COUNT));
        assertTrue(WandData.cycleSelectedSpell(stack, CAPACITY, SLOT_COUNT, 1));
        assertEquals(0, WandData.getSelectedSlot(stack, SLOT_COUNT));

        assertThrows(IllegalArgumentException.class, () -> WandData.cycleSelectedSpell(stack, CAPACITY, SLOT_COUNT, 0));
    }

    @Test
    public void emptySlotsRemainSelectable() {
        ItemStack stack = stack();
        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 1, SECOND_SPELL);
        assertTrue(WandData.selectSpell(stack, CAPACITY, SLOT_COUNT, 1));

        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 1, WandData.EMPTY_SPELL);

        assertEquals(1, WandData.getSelectedSlot(stack, SLOT_COUNT));
        assertEquals(WandData.EMPTY_SPELL, WandData.getSelectedSpell(stack, SLOT_COUNT));
        assertTrue(WandData.selectSpell(stack, CAPACITY, SLOT_COUNT, 1));
        assertFalse(WandData.selectSpell(stack, CAPACITY, SLOT_COUNT, SLOT_COUNT));
    }

    @Test
    public void selectionOnOtherwiseDefaultWandIsStoredSparselyAndRemovedOnReturnToZero() {
        ItemStack stack = stack();

        assertTrue(WandData.cycleSelectedSpell(stack, CAPACITY, SLOT_COUNT, 1));
        NBTTagCompound selectedState = state(stack);
        assertEquals(1, selectedState.getInteger("selected"));
        assertFalse(selectedState.hasKey("slots"));
        assertFalse(selectedState.hasKey("mana"));

        assertTrue(WandData.cycleSelectedSpell(stack, CAPACITY, SLOT_COUNT, -1));
        assertNull(stack.getTagCompound());
    }

    @Test
    public void allEmptyWandStillCyclesBetweenSlots() {
        ItemStack stack = stack();
        WandData.setSpells(
            stack,
            CAPACITY,
            SLOT_COUNT,
            Arrays.asList(
                WandData.EMPTY_SPELL,
                WandData.EMPTY_SPELL,
                WandData.EMPTY_SPELL,
                WandData.EMPTY_SPELL,
                WandData.EMPTY_SPELL));

        assertTrue(WandData.cycleSelectedSpell(stack, CAPACITY, SLOT_COUNT, 1));
        assertEquals(1, WandData.getSelectedSlot(stack, SLOT_COUNT));
        assertEquals(WandData.EMPTY_SPELL, WandData.getSelectedSpell(stack, SLOT_COUNT));
    }

    @Test
    public void replacingLayoutUsesOneValidatedCanonicalWrite() {
        ItemStack stack = stack();
        WandData.setMana(stack, CAPACITY, SLOT_COUNT, 300);
        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 2, THIRD_SPELL);
        WandData.selectSpell(stack, CAPACITY, SLOT_COUNT, 2);

        WandData.setSpells(
            stack,
            CAPACITY,
            SLOT_COUNT,
            Arrays.asList(SECOND_SPELL, WandData.EMPTY_SPELL, THIRD_SPELL, WandData.EMPTY_SPELL, WandData.EMPTY_SPELL));

        assertEquals(300, WandData.getMana(stack, CAPACITY));
        assertEquals(2, WandData.getSelectedSlot(stack, SLOT_COUNT));
        assertEquals(THIRD_SPELL, WandData.getSelectedSpell(stack, SLOT_COUNT));
        assertThrows(
            IllegalArgumentException.class,
            () -> WandData.setSpells(stack, CAPACITY, SLOT_COUNT, Arrays.asList(SECOND_SPELL)));
        assertThrows(
            NullPointerException.class,
            () -> WandData.setSpells(
                stack,
                CAPACITY,
                SLOT_COUNT,
                Arrays.asList(SECOND_SPELL, null, THIRD_SPELL, WandData.EMPTY_SPELL, WandData.EMPTY_SPELL)));
    }

    @Test
    public void canonicalWritesPruneUnknownAndOutOfRangeSlotsWithoutRemovingOtherData() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound state = new NBTTagCompound();
        NBTTagList slots = new NBTTagList();
        slots.appendTag(slot(1, SECOND_SPELL.toString()));
        slots.appendTag(slot(99, THIRD_SPELL.toString()));
        slots.appendTag(slot(2, "Bad ID"));
        state.setInteger("v", WandData.DATA_VERSION);
        state.setTag("slots", slots);
        state.setString("junk", "remove me");
        root.setTag(STATE_KEY, state);
        root.setString("displayOwner", "keep me");
        stack.setTagCompound(root);

        WandData.sanitize(stack, CAPACITY, SLOT_COUNT);

        NBTTagList canonicalSlots = state(stack).getTagList("slots", NBT.TAG_COMPOUND);
        assertEquals(1, canonicalSlots.tagCount());
        assertFalse(state(stack).hasKey("junk"));
        assertEquals(
            "keep me",
            stack.getTagCompound()
                .getString("displayOwner"));
    }

    @Test
    public void legacySelectionMigratesIntoFirstSlotAndPreservesMana() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound legacy = new NBTTagCompound();
        legacy.setInteger("v", 1);
        legacy.setInteger("mana", 300);
        legacy.setString("spell", SECOND_SPELL.toString());
        root.setTag(STATE_KEY, legacy);
        stack.setTagCompound(root);

        assertEquals(300, WandData.getMana(stack, CAPACITY));
        assertEquals(SECOND_SPELL, WandData.getSelectedSpell(stack, SLOT_COUNT));

        WandData.sanitize(stack, CAPACITY, SLOT_COUNT);
        assertEquals(WandData.DATA_VERSION, state(stack).getInteger("v"));
        assertFalse(state(stack).hasKey("spell"));
        assertEquals(
            SECOND_SPELL,
            WandData.getSpells(stack, SLOT_COUNT)
                .get(0));
    }

    @Test
    public void versionTwoLayoutMigratesWithoutInventingCooldowns() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound previous = new NBTTagCompound();
        NBTTagList slots = new NBTTagList();
        slots.appendTag(slot(1, SECOND_SPELL.toString()));
        previous.setInteger("v", 2);
        previous.setInteger("mana", 321);
        previous.setInteger("selected", 1);
        previous.setTag("slots", slots);
        root.setTag(STATE_KEY, previous);
        stack.setTagCompound(root);

        assertEquals(321, WandData.getMana(stack, CAPACITY));
        assertEquals(SECOND_SPELL, WandData.getSelectedSpell(stack, SLOT_COUNT));
        assertEquals(0, WandData.getSelectedCooldown(stack, SLOT_COUNT));

        WandData.sanitize(stack, CAPACITY, SLOT_COUNT);
        assertEquals(WandData.DATA_VERSION, state(stack).getInteger("v"));
        assertFalse(state(stack).hasKey("cooldown"));
        assertFalse(state(stack).hasKey("maxCooldown"));
    }

    @Test
    public void unsupportedStateReadsAsDefaultsAndCanBeCleaned() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound future = new NBTTagCompound();
        future.setInteger("v", WandData.DATA_VERSION + 1);
        future.setInteger("mana", 1);
        root.setTag(STATE_KEY, future);
        stack.setTagCompound(root);

        assertEquals(CAPACITY, WandData.getMana(stack, CAPACITY));
        assertEquals(WandData.DEFAULT_SPELL, WandData.getSelectedSpell(stack, SLOT_COUNT));

        WandData.sanitize(stack, CAPACITY, SLOT_COUNT);
        assertNull(stack.getTagCompound());
    }

    @Test
    public void consumptionIsAtomicAtTheStorageBoundary() {
        ItemStack stack = stack();

        assertTrue(WandData.consumeMana(stack, CAPACITY, SLOT_COUNT, 5));
        assertEquals(695, WandData.getMana(stack, CAPACITY));
        assertFalse(WandData.consumeMana(stack, CAPACITY, SLOT_COUNT, 700));
        assertEquals(695, WandData.getMana(stack, CAPACITY));
        assertThrows(IllegalArgumentException.class, () -> WandData.consumeMana(stack, CAPACITY, SLOT_COUNT, -1));
    }

    @Test
    public void progressionIsSparseSaturatingAndPreservedByOtherMutations() {
        ItemStack stack = stack();
        assertEquals(0, WandData.getProgression(stack));

        WandData.setProgression(stack, CAPACITY, SLOT_COUNT, 1495);
        assertEquals(1495, WandData.getProgression(stack));
        assertEquals(1495, state(stack).getInteger("progression"));

        WandData.setMana(stack, CAPACITY, SLOT_COUNT, 600);
        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 2, THIRD_SPELL);
        WandData.setCooldown(stack, CAPACITY, SLOT_COUNT, 2, 8);
        assertEquals(1495, WandData.getProgression(stack));

        assertEquals(1505, WandData.addProgression(stack, CAPACITY, SLOT_COUNT, 10));
        WandData.setProgression(stack, CAPACITY, SLOT_COUNT, Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, WandData.addProgression(stack, CAPACITY, SLOT_COUNT, Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> WandData.addProgression(stack, CAPACITY, SLOT_COUNT, -1));

        WandData.setMana(stack, CAPACITY, SLOT_COUNT, CAPACITY);
        WandData.setSpell(stack, CAPACITY, SLOT_COUNT, 2, WandData.EMPTY_SPELL);
        WandData.setCooldown(stack, CAPACITY, SLOT_COUNT, 2, 0);
        WandData.setProgression(stack, CAPACITY, SLOT_COUNT, 0);
        assertNull(stack.getTagCompound());
    }

    @Test
    public void versionThreeWandsRetainCooldownsWhenCanonicalized() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound stored = new NBTTagCompound();
        stored.setInteger("v", 3);
        stored.setIntArray("cooldown", new int[] { 7, 0, 0, 0, 0 });
        stored.setIntArray("maxCooldown", new int[] { 9, 0, 0, 0, 0 });
        root.setTag(STATE_KEY, stored);
        stack.setTagCompound(root);

        WandData.sanitize(stack, CAPACITY, SLOT_COUNT);

        assertEquals(WandData.DATA_VERSION, state(stack).getInteger("v"));
        assertEquals(7, WandData.getCooldown(stack, SLOT_COUNT, 0));
        assertEquals(9, WandData.getMaximumCooldown(stack, SLOT_COUNT, 0));
        assertEquals(0, WandData.getProgression(stack));
    }

    private static ItemStack stack() {
        return new ItemStack(Items.stick);
    }

    private static WandItem testWand() {
        return new WandItem() {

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
        };
    }

    private static NBTTagCompound state(ItemStack stack) {
        assertTrue(
            stack.getTagCompound()
                .hasKey(STATE_KEY, NBT.TAG_COMPOUND));
        return stack.getTagCompound()
            .getCompoundTag(STATE_KEY);
    }

    private static NBTTagCompound slot(int index, String spellId) {
        NBTTagCompound slot = new NBTTagCompound();
        slot.setInteger("i", index);
        slot.setString("id", spellId);
        return slot;
    }
}
