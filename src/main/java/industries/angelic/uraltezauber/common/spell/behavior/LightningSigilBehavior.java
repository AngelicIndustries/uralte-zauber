package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.common.entity.EntityLightningSigil;
import industries.angelic.uraltezauber.common.entity.EntitySigil;
import industries.angelic.uraltezauber.common.spell.LightningSigilStats;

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
    protected double footprintRadius(SpellCastContext context) {
        LightningSigilStats stats = LightningSigilStats.resolve(context.getProfile());
        return stats.isSupported() ? stats.getEffectRadius() : 0;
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
