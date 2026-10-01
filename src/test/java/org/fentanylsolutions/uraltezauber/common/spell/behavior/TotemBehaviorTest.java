package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class TotemBehaviorTest {

    @Test
    public void everyConfiguredPotencyTierAddsATargetWithoutRoundingLossOrOverflow() {
        double saved = GameplayConfig.elementalWandPotencyIncreasePerTier;
        try {
            GameplayConfig.elementalWandPotencyIncreasePerTier = .15;
            assertEquals(1, TotemBehavior.targetCount(1, 1));
            assertEquals(2, TotemBehavior.targetCount(1, 1.15));
            assertEquals(4, TotemBehavior.targetCount(1, 1.45));
            assertEquals(64, TotemBehavior.targetCount(Integer.MAX_VALUE, 100));
            GameplayConfig.elementalWandPotencyIncreasePerTier = 0;
            assertEquals(1, TotemBehavior.targetCount(1, 2));
        } finally {
            GameplayConfig.elementalWandPotencyIncreasePerTier = saved;
        }
    }
}
