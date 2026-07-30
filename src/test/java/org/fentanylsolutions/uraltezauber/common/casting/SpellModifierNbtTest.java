package org.fentanylsolutions.uraltezauber.common.casting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifierKey;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.junit.Test;

public class SpellModifierNbtTest {

    @Test
    public void decodesLocalAndAddonNumericModifiers() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setDouble("potency", 2.5);
        tag.setInteger("addon:focus", 3);

        SpellModifiers modifiers = SpellModifierNbt.decode(tag, 10);

        assertEquals(2.5, modifiers.get(key("uraltezauber", "potency")), 0);
        assertEquals(3, modifiers.get(key("addon", "focus")), 0);
    }

    @Test
    public void rejectsNonNumericAndOutOfRangeValues() {
        NBTTagCompound text = new NBTTagCompound();
        text.setString("potency", "two");
        NBTTagCompound excessive = new NBTTagCompound();
        excessive.setDouble("potency", 10.01);
        NBTTagCompound negative = new NBTTagCompound();
        negative.setDouble("potency", -0.01);

        assertThrows(IllegalArgumentException.class, () -> SpellModifierNbt.decode(text, 10));
        assertThrows(IllegalArgumentException.class, () -> SpellModifierNbt.decode(excessive, 10));
        assertThrows(IllegalArgumentException.class, () -> SpellModifierNbt.decode(negative, 10));
    }

    private static SpellModifierKey key(String namespace, String path) {
        return new SpellModifierKey(new ResourceLocation(namespace, path));
    }
}
