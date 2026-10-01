package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class TransienceBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player) || ModPotions.transience == null
            || player.isPotionActive(ModPotions.transience)) return false;
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (duration <= 0) return false;
        player.addPotionEffect(new PotionEffect(ModPotions.transience.id, duration));
        player.addPotionEffect(new PotionEffect(Potion.invisibility.id, duration));
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.TRANSIENCE, player);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.transience", 1, 1);
        return true;
    }
}
