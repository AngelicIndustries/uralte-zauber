package org.fentanylsolutions.uraltezauber.client.gui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SpellBookChartTest {

    @Test
    public void theManaAxisEndsOnARoundAmountMarkedInRoundSteps() {
        assertEquals(50, GuiSpellBook.niceCeiling(40), 0);
        assertEquals(10, GuiSpellBook.niceCeiling(8), 0);
        assertEquals(20, GuiSpellBook.niceCeiling(16), 0);
        assertEquals(25, GuiSpellBook.niceCeiling(22.4), 0);
        assertEquals(100, GuiSpellBook.niceCeiling(64), 0);
        // 0, 10, ... 50; 0, 2, ... 10; 0, 5, ... 20; 0, 5, ... 25
        assertEquals(10, 50 / GuiSpellBook.niceTicks(50), 0);
        assertEquals(2, 10 / GuiSpellBook.niceTicks(10), 0);
        assertEquals(5, 20 / GuiSpellBook.niceTicks(20), 0);
        assertEquals(5, 25 / GuiSpellBook.niceTicks(25), 0);
    }
}
