package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningSigil;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySigil;
import org.fentanylsolutions.uraltezauber.common.spell.LightningSigilStats;

/** Official floor-only ranged placement for permanent Lightning Sigils. */
public final class LightningSigilBehavior extends SigilBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.lightning_sigil";

    @Override
    protected EntitySigil createSigil(SpellCastContext context, MovingObjectPosition hit) {
        LightningSigilStats stats = LightningSigilStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return null;
        }
        return new EntityLightningSigil(
            context.getWorld(),
            context.getOwner(),
            hit.hitVec.xCoord,
            hit.hitVec.yCoord,
            hit.hitVec.zCoord,
            stats);
    }

    @Override
    protected Class<? extends EntitySigil> getSigilClass() {
        return EntityLightningSigil.class;
    }

    @Override
    protected String getCastSound() {
        return CAST_SOUND;
    }
}
