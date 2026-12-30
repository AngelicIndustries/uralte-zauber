package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.entity.EntityCombustionRune;
import industries.angelic.uraltezauber.common.entity.EntitySigil;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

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

    /** The rune's fixed two-block footprint, as {@link EntityCombustionRune} lays it. */
    @Override
    protected double footprintRadius(SpellCastContext context) {
        return 1;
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
