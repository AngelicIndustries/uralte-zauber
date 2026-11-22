package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

/** The spells that conjure an item or armour, which a sneaking cast dismisses again. */
public final class ConjuringSpells {

    /** Whether casting this spell while sneaking dismisses what it conjured, wherever the caster looks. */
    public static boolean dismissedBySneaking(ResourceLocation spellId) {
        if (spellId == null || !SpellDataManager.loaded()) return false;
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) return false;
        SpellBehavior behavior = SpellCasting.behaviors()
            .get(definition.getBehaviorId());
        return behavior instanceof ConjureItemBehavior || behavior instanceof ConjureArmourBehavior;
    }

    private ConjuringSpells() {}
}
