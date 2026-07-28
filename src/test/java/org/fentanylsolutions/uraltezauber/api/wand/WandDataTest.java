package org.fentanylsolutions.uraltezauber.api.wand;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.junit.Test;

public class WandDataTest {

    private static final int CAPACITY = 700;
    private static final String STATE_KEY = "uraltezauber:wand";
    private static final ResourceLocation OTHER_SPELL = new ResourceLocation("addon", "other_spell");

    @Test
    public void untouchedStackIsFullAndUsesDefaultSpellWithoutNbt() {
        ItemStack stack = stack();

        assertEquals(CAPACITY, WandData.getMana(stack, CAPACITY));
        assertEquals(WandData.DEFAULT_SPELL, WandData.getSelectedSpell(stack));
        assertNull(stack.getTagCompound());
    }

    @Test
    public void depletedManaIsClampedAndStoredSparsely() {
        ItemStack stack = stack();

        WandData.setMana(stack, CAPACITY, 450);
        NBTTagCompound state = state(stack);
        assertEquals(WandData.DATA_VERSION, state.getInteger("v"));
        assertEquals(450, state.getInteger("mana"));
        assertFalse(state.hasKey("spell"));
        assertEquals(
            2,
            state.func_150296_c()
                .size());

        WandData.setMana(stack, CAPACITY, -10);
        assertEquals(0, WandData.getMana(stack, CAPACITY));
        WandData.setMana(stack, CAPACITY, CAPACITY + 10);
        assertNull(stack.getTagCompound());
    }

    @Test
    public void selectionUsesStableStringIdsAndDefaultSelectionIsOmitted() {
        ItemStack stack = stack();

        WandData.setSelectedSpell(stack, CAPACITY, OTHER_SPELL);
        assertEquals(OTHER_SPELL, WandData.getSelectedSpell(stack));
        assertEquals(OTHER_SPELL.toString(), state(stack).getString("spell"));
        assertFalse(state(stack).hasKey("mana"));

        WandData.setSelectedSpell(stack, CAPACITY, WandData.DEFAULT_SPELL);
        assertNull(stack.getTagCompound());
    }

    @Test
    public void canonicalWritesPruneUnknownStateWithoutRemovingOtherItemData() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger("v", WandData.DATA_VERSION);
        state.setInteger("mana", 300);
        state.setString("junk", "remove me");
        root.setTag(STATE_KEY, state);
        root.setString("displayOwner", "keep me");
        stack.setTagCompound(root);

        WandData.sanitize(stack, CAPACITY);

        assertEquals(300, WandData.getMana(stack, CAPACITY));
        assertFalse(state(stack).hasKey("junk"));
        assertEquals(
            "keep me",
            stack.getTagCompound()
                .getString("displayOwner"));
    }

    @Test
    public void unsupportedOrMalformedStateReadsAsDefaultsAndCanBeCleaned() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger("v", WandData.DATA_VERSION + 1);
        state.setInteger("mana", 1);
        state.setString("spell", "Bad ID");
        root.setTag(STATE_KEY, state);
        stack.setTagCompound(root);

        assertEquals(CAPACITY, WandData.getMana(stack, CAPACITY));
        assertEquals(WandData.DEFAULT_SPELL, WandData.getSelectedSpell(stack));

        WandData.sanitize(stack, CAPACITY);
        assertNull(stack.getTagCompound());

        state = new NBTTagCompound();
        state.setInteger("v", WandData.DATA_VERSION);
        state.setString("spell", "Bad ID");
        root.setTag(STATE_KEY, state);
        stack.setTagCompound(root);
        assertEquals(WandData.DEFAULT_SPELL, WandData.getSelectedSpell(stack));
    }

    @Test
    public void consumptionIsAtomicAtTheStorageBoundary() {
        ItemStack stack = stack();

        assertTrue(WandData.consumeMana(stack, CAPACITY, 5));
        assertEquals(695, WandData.getMana(stack, CAPACITY));
        assertFalse(WandData.consumeMana(stack, CAPACITY, 700));
        assertEquals(695, WandData.getMana(stack, CAPACITY));
        assertThrows(IllegalArgumentException.class, () -> WandData.consumeMana(stack, CAPACITY, -1));
    }

    private static ItemStack stack() {
        return new ItemStack(Items.stick);
    }

    private static NBTTagCompound state(ItemStack stack) {
        assertTrue(
            stack.getTagCompound()
                .hasKey(STATE_KEY, NBT.TAG_COMPOUND));
        return stack.getTagCompound()
            .getCompoundTag(STATE_KEY);
    }
}
