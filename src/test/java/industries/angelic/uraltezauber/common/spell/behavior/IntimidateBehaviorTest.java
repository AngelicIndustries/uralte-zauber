package industries.angelic.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;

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
