package org.fentanylsolutions.uraltezauber.api.spellbook;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.junit.Test;

public class SpellBookDataTest {

    private static final String STATE_KEY = "uraltezauber:spell_book";
    private static final ResourceLocation SPELL_ID = new ResourceLocation("addon", "test_spell");

    @Test
    public void blankBookHasNoImplicitSpellOrNbt() {
        ItemStack stack = stack();

        assertNull(SpellBookData.getSpellId(stack));
        assertNull(stack.getTagCompound());
    }

    @Test
    public void spellUsesStableVersionedStringStorage() {
        ItemStack stack = stack();

        SpellBookData.setSpellId(stack, SPELL_ID);

        assertEquals(SPELL_ID, SpellBookData.getSpellId(stack));
        NBTTagCompound state = stack.getTagCompound()
            .getCompoundTag(STATE_KEY);
        assertEquals(SpellBookData.DATA_VERSION, state.getInteger("v"));
        assertEquals(SPELL_ID.toString(), state.getString("id"));
    }

    @Test
    public void clearingPrunesOnlySpellBookState() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        root.setString("owner", "keep");
        stack.setTagCompound(root);
        SpellBookData.setSpellId(stack, SPELL_ID);

        SpellBookData.clear(stack);

        assertNull(SpellBookData.getSpellId(stack));
        assertFalse(
            stack.getTagCompound()
                .hasKey(STATE_KEY));
        assertEquals(
            "keep",
            stack.getTagCompound()
                .getString("owner"));
    }

    @Test
    public void unsupportedOrMalformedStateIsNotAUsableBook() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger("v", SpellBookData.DATA_VERSION);
        state.setString("id", "Bad ID");
        root.setTag(STATE_KEY, state);
        stack.setTagCompound(root);

        assertNull(SpellBookData.getSpellId(stack));

        state.setString("id", SPELL_ID.toString());
        state.setInteger("v", SpellBookData.DATA_VERSION + 1);
        assertNull(SpellBookData.getSpellId(stack));
        assertTrue(root.hasKey(STATE_KEY, NBT.TAG_COMPOUND));
    }

    @Test
    public void clearingSoleStateRestoresTaglessStack() {
        ItemStack stack = stack();
        SpellBookData.setSpellId(stack, SPELL_ID);

        SpellBookData.setSpellId(stack, null);

        assertNull(stack.getTagCompound());
    }

    private static ItemStack stack() {
        return new ItemStack(Items.book);
    }
}
