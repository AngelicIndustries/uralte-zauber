package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.junit.Test;

public class IntimidateBehaviorTest {

    @Test
    public void executableOfficialBehaviorOverridesIncorrectDispenserJsonFlag() {
        IntimidateBehavior behavior = new IntimidateBehavior();

        assertFalse(behavior.supportsCast(null, SpellCastSource.DISPENSER));
        assertTrue(behavior.supportsCast(null, SpellCastSource.COMMAND));
        assertTrue(behavior.supportsCast(null, SpellCastSource.NPC));
        assertTrue(behavior.supportsCast(null, SpellCastSource.WAND));
    }
}
