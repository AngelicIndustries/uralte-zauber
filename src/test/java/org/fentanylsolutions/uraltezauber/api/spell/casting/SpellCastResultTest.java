package org.fentanylsolutions.uraltezauber.api.spell.casting;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SpellCastResultTest {

    @Test
    public void cancellationAndForfeitAreSilentFailures() {
        assertFalse(SpellCastResult.SUCCESS.shouldNotifyPlayer());
        assertFalse(SpellCastResult.CANCELED.shouldNotifyPlayer());
        assertFalse(SpellCastResult.FORFEIT.shouldNotifyPlayer());
        assertTrue(SpellCastResult.INSUFFICIENT_MANA.shouldNotifyPlayer());
    }
}
