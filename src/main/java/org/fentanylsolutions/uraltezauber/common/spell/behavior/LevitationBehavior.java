package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.spell.LevitationMovement;
import org.fentanylsolutions.uraltezauber.common.spell.LevitationStats;

/** Official player-only continuous Levitation movement. */
public final class LevitationBehavior implements ContinuousSpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean castTick(ContinuousSpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player) || !player.isEntityAlive()) {
            return false;
        }
        return LevitationMovement.apply(player, LevitationStats.resolve(context.getProfile()));
    }
}
