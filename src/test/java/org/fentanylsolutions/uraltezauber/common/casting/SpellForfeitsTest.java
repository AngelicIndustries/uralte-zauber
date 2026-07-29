package org.fentanylsolutions.uraltezauber.common.casting;

import static org.junit.Assert.assertEquals;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.junit.Test;

public class SpellForfeitsTest {

    @Test
    public void tierRollUsesOfficialTwentySixtyTwentyDistributionBoundaries() {
        assertEquals(SpellTier.NOVICE, SpellForfeits.adjustTier(SpellTier.APPRENTICE, 0.0F));
        assertEquals(SpellTier.APPRENTICE, SpellForfeits.adjustTier(SpellTier.APPRENTICE, 0.2F));
        assertEquals(SpellTier.APPRENTICE, SpellForfeits.adjustTier(SpellTier.APPRENTICE, 0.8F));
        assertEquals(SpellTier.ADVANCED, SpellForfeits.adjustTier(SpellTier.APPRENTICE, 0.81F));
    }

    @Test
    public void tierAdjustmentClampsAtRegistryEnds() {
        assertEquals(SpellTier.NOVICE, SpellForfeits.adjustTier(SpellTier.NOVICE, 0.0F));
        assertEquals(SpellTier.MASTER, SpellForfeits.adjustTier(SpellTier.MASTER, 1.0F));
    }
}
