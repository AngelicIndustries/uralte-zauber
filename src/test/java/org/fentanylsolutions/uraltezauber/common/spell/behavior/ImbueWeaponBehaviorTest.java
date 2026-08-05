package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import org.fentanylsolutions.uraltezauber.common.enchantment.ImbuementWeapons;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class ImbueWeaponBehaviorTest {

    @Test
    public void potencyUsesOfficialTierLevelFormula() {
        double oldValue = GameplayConfig.elementalWandPotencyIncreasePerTier;
        GameplayConfig.elementalWandPotencyIncreasePerTier = 0.15;
        try {
            assertEquals(1, ImbueWeaponBehavior.levelForPotency(1));
            assertEquals(2, ImbueWeaponBehavior.levelForPotency(1.3));
            assertEquals(3, ImbueWeaponBehavior.levelForPotency(1.45));
            assertEquals(4, ImbueWeaponBehavior.levelForPotency(1.6));
            assertEquals(4, ImbueWeaponBehavior.levelForPotency(10));
        } finally {
            GameplayConfig.elementalWandPotencyIncreasePerTier = oldValue;
        }
    }

    @Test
    public void bowDamageUsesOfficialPerLevelBonus() {
        assertEquals(3, ImbuementWeapons.bowDamage(2, 1), 0);
        assertEquals(4.5, ImbuementWeapons.bowDamage(2, 4), 0);
    }
}
