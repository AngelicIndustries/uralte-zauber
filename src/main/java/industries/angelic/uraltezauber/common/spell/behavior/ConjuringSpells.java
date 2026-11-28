package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SneakCastUndoes;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

/** The spells whose sneaking cast undoes what they made: a conjured item or armour, a spectral door. */
public final class ConjuringSpells {

    /** Whether casting this spell while sneaking undoes what it made, wherever the caster looks. */
    public static boolean dismissedBySneaking(ResourceLocation spellId) {
        if (spellId == null || !SpellDataManager.loaded()) return false;
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) return false;
        SpellBehavior behavior = SpellCasting.behaviors()
            .get(definition.getBehaviorId());
        return behavior instanceof SneakCastUndoes || behavior instanceof ConjureArmourBehavior;
    }

    private ConjuringSpells() {}
}
