package org.fentanylsolutions.uraltezauber.api.workbench;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class ScrollBindingCostsTest {

    @Test
    public void instantScrollCostScalesWithStackCountAndRoundsSourceItemsUp() {
        long mana = ScrollBindingCosts.totalMana(5, 16, false, 120);

        assertEquals(80, mana);
        assertEquals(1, ScrollBindingCosts.sourceItemsRequired(mana, 100));
    }

    @Test
    public void continuousScrollPaysForTheFullSixSecondDuration() {
        long mana = ScrollBindingCosts.totalMana(5, 16, true, 120);

        assertEquals(480, mana);
        assertEquals(5, ScrollBindingCosts.sourceItemsRequired(mana, 100));
    }

    @Test
    public void freeSpellsDoNotConsumeAProvidingCrystal() {
        assertEquals(0, ScrollBindingCosts.sourceItemsRequired(0, 100));
    }

    @Test
    public void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ScrollBindingCosts.totalMana(-1, 1, false, 120));
        assertThrows(IllegalArgumentException.class, () -> ScrollBindingCosts.totalMana(1, 0, false, 120));
        assertThrows(IllegalArgumentException.class, () -> ScrollBindingCosts.sourceItemsRequired(1, 0));
    }
}
