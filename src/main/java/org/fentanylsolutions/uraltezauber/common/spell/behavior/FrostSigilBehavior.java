package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFrostSigil;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySigil;
import org.fentanylsolutions.uraltezauber.common.spell.FrostSigilStats;

/** Official floor-only ranged placement for permanent Frost Sigils. */
public final class FrostSigilBehavior extends SigilBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.frost_sigil";

    @Override
    protected EntitySigil createSigil(SpellCastContext context, MovingObjectPosition hit) {
        FrostSigilStats stats = FrostSigilStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return null;
        }
        return new EntityFrostSigil(
            context.getWorld(),
            context.getOwner(),
            hit.hitVec.xCoord,
            hit.hitVec.yCoord,
            hit.hitVec.zCoord,
            stats);
    }

    @Override
    protected Class<? extends EntitySigil> getSigilClass() {
        return EntityFrostSigil.class;
    }

    @Override
    protected String getCastSound() {
        return CAST_SOUND;
    }
}
