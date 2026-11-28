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

    @Test
    public void wholeNumbersAreMarkedOneByOneOnlyWhileFew() {
        // Three minions: a mark at 1, 2 and 3
        assertEquals(3, GuiSpellBook.wholeTop(3), 1.0E-9);
        assertEquals(1, GuiSpellBook.wholeStep(GuiSpellBook.wholeTop(3)), 1.0E-9);
        // Nineteen items smelted: up to 20, a mark every 5, never at a fraction
        assertEquals(20, GuiSpellBook.wholeTop(19), 1.0E-9);
        assertEquals(5, GuiSpellBook.wholeStep(20), 1.0E-9);
        assertEquals(2, GuiSpellBook.wholeStep(GuiSpellBook.wholeTop(7)), 1.0E-9);
        assertEquals(10, GuiSpellBook.wholeStep(50), 1.0E-9);
    }

    @Test
    public void aTicksUpkeepReadsToTwoPlaces() {
        assertEquals("0.8", GuiSpellBook.perTick(0.8));
        assertEquals("0.23", GuiSpellBook.perTick(0.225));
        assertEquals("2", GuiSpellBook.perTick(2));
        assertEquals("12.5", GuiSpellBook.perTick(12.5));
    }
}
