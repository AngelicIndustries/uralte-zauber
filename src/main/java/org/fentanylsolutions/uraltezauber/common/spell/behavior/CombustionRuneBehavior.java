package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityCombustionRune;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySigil;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class CombustionRuneBehavior extends SigilBehavior {

    @Override
    protected EntitySigil createSigil(SpellCastContext context, MovingObjectPosition hit) {
        double blast = context.getProfile()
            .scale(BuiltInSpellProperties.BLAST_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(blast) || blast < 0 || blast > 32) return null;
        return new EntityCombustionRune(
            context.getWorld(),
            context.getOwner(),
            hit.hitVec.xCoord,
            hit.hitVec.yCoord,
            hit.hitVec.zCoord,
            (float) blast);
    }

    @Override
    protected Class<? extends EntitySigil> getSigilClass() {
        return EntityCombustionRune.class;
    }

    @Override
    protected String getCastSound() {
        return "uraltezauber:spell.combustion_rune";
    }
}
