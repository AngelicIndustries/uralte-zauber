package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class BuiltInSpellBehaviors {

    public static void register() {
        UralteZauberAPI.registerSpellBehavior(SpellIds.MAGIC_MISSILE, new MagicMissileBehavior());
    }

    private BuiltInSpellBehaviors() {}
}
