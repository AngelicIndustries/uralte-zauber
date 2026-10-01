package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class SatietyBehavior implements SpellBehavior {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.hasCaster() && origin.requireCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return supportsOrigin(origin) && source != SpellCastSource.NPC;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.hasCaster() && context.requireCaster() instanceof EntityPlayer player) || !player.getFoodStats()
            .needFood()) return false;
        int hunger = context.getProfile()
            .scale(BuiltInSpellProperties.HUNGER_POINTS, BuiltInSpellModifiers.POTENCY, SpellRounding.FLOOR);
        double saturation = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.SATURATION_MODIFIER);
        if (hunger <= 0 || !Double.isFinite(saturation) || saturation < 0) return false;
        player.getFoodStats()
            .addStats(Math.min(20, hunger), (float) Math.min(20, saturation));
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.SATIETY, player);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.satiety", .7F, 1.2F);
        return true;
    }
}
