package org.fentanylsolutions.uraltezauber.api.scroll;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.junit.Test;

public class SpellScrollDataTest {

    private static final String STATE_KEY = "uraltezauber:spell_scroll";
    private static final ResourceLocation SPELL_ID = new ResourceLocation("addon", "test_spell");

    @Test
    public void unboundStackHasNoImplicitSpellOrNbt() {
        ItemStack stack = stack();

        assertNull(SpellScrollData.getSpellId(stack));
        assertNull(stack.getTagCompound());
    }

    @Test
    public void spellUsesStableVersionedStringStorage() {
        ItemStack stack = stack();

        SpellScrollData.setSpellId(stack, SPELL_ID);

        assertEquals(SPELL_ID, SpellScrollData.getSpellId(stack));
        NBTTagCompound state = stack.getTagCompound()
            .getCompoundTag(STATE_KEY);
        assertEquals(SpellScrollData.DATA_VERSION, state.getInteger("v"));
        assertEquals(SPELL_ID.toString(), state.getString("id"));
    }

    @Test
    public void unsupportedOrMalformedStateIsNotUsable() {
        ItemStack stack = stack();
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger("v", SpellScrollData.DATA_VERSION);
        state.setString("id", "Bad ID");
        root.setTag(STATE_KEY, state);
        stack.setTagCompound(root);

        assertNull(SpellScrollData.getSpellId(stack));

        state.setString("id", SPELL_ID.toString());
        state.setInteger("v", SpellScrollData.DATA_VERSION + 1);
        assertNull(SpellScrollData.getSpellId(stack));
        assertTrue(root.hasKey(STATE_KEY, NBT.TAG_COMPOUND));
    }

    private static ItemStack stack() {
        return new ItemStack(Items.paper);
    }
}
