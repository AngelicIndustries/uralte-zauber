package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.common.entity.EntityFireSigil;
import industries.angelic.uraltezauber.common.entity.EntitySigil;
import industries.angelic.uraltezauber.common.spell.FireSigilStats;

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
    protected double footprintRadius(SpellCastContext context) {
        FireSigilStats stats = FireSigilStats.resolve(context.getProfile());
        return stats.isSupported() ? stats.getEffectRadius() : 0;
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
