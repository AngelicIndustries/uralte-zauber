package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFireSigil;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySigil;
import org.fentanylsolutions.uraltezauber.common.spell.FireSigilStats;

/** Official floor-only ranged placement for permanent Fire Sigils. */
public final class FireSigilBehavior extends SigilBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.fire_sigil";

    @Override
    protected EntitySigil createSigil(SpellCastContext context, MovingObjectPosition hit) {
        FireSigilStats stats = FireSigilStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return null;
        }
        return new EntityFireSigil(
            context.getWorld(),
            context.getOwner(),
            hit.hitVec.xCoord,
            hit.hitVec.yCoord,
            hit.hitVec.zCoord,
            stats);
    }

    @Override
    protected Class<? extends EntitySigil> getSigilClass() {
        return EntityFireSigil.class;
    }

    @Override
    protected String getCastSound() {
        return CAST_SOUND;
    }
}
