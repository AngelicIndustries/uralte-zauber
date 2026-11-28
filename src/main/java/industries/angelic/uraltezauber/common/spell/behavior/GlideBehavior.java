package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.spell.GlideMovement;
import industries.angelic.uraltezauber.common.spell.GlideStats;

/** Official player-only continuous Glide movement. */
public final class GlideBehavior implements ContinuousSpellBehavior {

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
        GlideStats stats = GlideStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        // Casting still succeeds on the ground and in water, matching the
        // original spell; movement only begins during a sufficiently fast fall.
        GlideMovement.apply(player, stats);
        return true;
    }
}
