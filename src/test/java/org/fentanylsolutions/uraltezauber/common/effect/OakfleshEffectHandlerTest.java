package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class OakfleshEffectHandlerTest {

    @Test
    public void simulatesThreeAdditionalArmorPointsWithoutExistingArmor() {
        assertEquals(8.8F, OakfleshEffectHandler.applyArmorBonus(10, 0, 3), 0.0001F);
    }

    @Test
    public void composesWithExistingArmorInsteadOfApplyingFlatResistance() {
        assertEquals(8F, OakfleshEffectHandler.applyArmorBonus(10, 10, 3), 0.0001F);
    }

    @Test
    public void capsEffectiveArmorAtTwentyPoints() {
        assertEquals(10F / 1.2F, OakfleshEffectHandler.applyArmorBonus(10, 19, 3), 0.0001F);
    }

    @Test
    public void ignoresInvalidOrDisabledBonuses() {
        assertEquals(10F, OakfleshEffectHandler.applyArmorBonus(10, 5, 0), 0);
        assertEquals(10F, OakfleshEffectHandler.applyArmorBonus(10, 5, Double.NaN), 0);
    }
}
