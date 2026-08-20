package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ItemWizardWandTest {

    @Test
    public void cooldownPreventsClientUsePoseUntilItExpires() {
        assertFalse(ItemWizardWand.shouldBeginClientUse(false, 20));
        assertFalse(ItemWizardWand.shouldBeginClientUse(false, 1));
        assertTrue(ItemWizardWand.shouldBeginClientUse(false, 0));
    }

    @Test
    public void creativeModeIgnoresWandCooldown() {
        assertTrue(ItemWizardWand.shouldBeginClientUse(true, 20));
    }
}
