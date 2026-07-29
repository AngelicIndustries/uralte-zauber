package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertEquals;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.junit.Test;

public class ItemSpellBookTest {

    @Test
    public void everyElementHasTheOfficialDisplayColor() {
        assertEquals(0xAAAAAA, ItemSpellBook.elementColor(SpellElement.MAGIC));
        assertEquals(0xAA0000, ItemSpellBook.elementColor(SpellElement.FIRE));
        assertEquals(0x55FFFF, ItemSpellBook.elementColor(SpellElement.ICE));
        assertEquals(0x00AAAA, ItemSpellBook.elementColor(SpellElement.LIGHTNING));
        assertEquals(0xAA00AA, ItemSpellBook.elementColor(SpellElement.NECROMANCY));
        assertEquals(0x00AA00, ItemSpellBook.elementColor(SpellElement.EARTH));
        assertEquals(0x55FF55, ItemSpellBook.elementColor(SpellElement.SORCERY));
        assertEquals(0xFFFF55, ItemSpellBook.elementColor(SpellElement.HEALING));
    }
}
