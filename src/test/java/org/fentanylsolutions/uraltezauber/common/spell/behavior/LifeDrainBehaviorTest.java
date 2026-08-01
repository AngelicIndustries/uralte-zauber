package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LifeDrainBehaviorTest {

    @Test
    public void damagesAndHealsEveryTenCastingTicks() {
        assertFalse(LifeDrainBehavior.isDamageTick(1));
        assertFalse(LifeDrainBehavior.isDamageTick(9));
        assertTrue(LifeDrainBehavior.isDamageTick(10));
        assertTrue(LifeDrainBehavior.isDamageTick(20));
    }

    @Test
    public void healsByTheOfficialFractionOfDealtDamage() {
        assertEquals(0.7F, LifeDrainBehavior.healingAmount(2, 0.35F), 0.0001F);
        assertEquals(1.4F, LifeDrainBehavior.healingAmount(4, 0.35F), 0.0001F);
    }
}
