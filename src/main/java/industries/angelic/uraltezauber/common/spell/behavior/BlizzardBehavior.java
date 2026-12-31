package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.entity.EntityBlizzard;
import industries.angelic.uraltezauber.common.entity.EntityMagicConstruct;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.spell.BlizzardStats;

/** Official block-ray placement for the freely suspended Blizzard construct. */
public final class BlizzardBehavior implements SpellBehavior, PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.blizzard";

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        BlizzardStats stats = BlizzardStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }
        EntityBlizzard blizzard = aimed(context, stats);
        if (EntityMagicConstruct.anyStanding(overlaps(blizzard)) || !context.getWorld()
            .spawnEntityInWorld(blizzard)) {
            return false;
        }
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }

    /** The blizzard a cast in this context raises, not yet in the world: where its ray strikes a block, or ends. */
    private static EntityBlizzard aimed(SpellCastContext context, BlizzardStats stats) {
        SpellRayTrace trace = RayCasting.traceBlocks(context.getOrigin(), stats.getRange(), false, false);
        MovingObjectPosition hit = trace.getHit();
        Vec3 position = hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? hit.hitVec
            : trace.getEnd();
        return new EntityBlizzard(
            context.getWorld(),
            context.getOwner(),
            position.xCoord,
            position.yCoord,
            position.zCoord,
            stats);
    }

    /** The blizzards standing where {@code blizzard} would. */
    @SuppressWarnings("unchecked")
    private static List<EntityBlizzard> overlaps(EntityBlizzard blizzard) {
        return blizzard.worldObj.getEntitiesWithinAABB(EntityBlizzard.class, blizzard.boundingBox);
    }

    /** Not where a blizzard stands, but the caster's own sustained one, which a recast replaces; nothing is drawn. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        SpellCastContext context = RaySpellBehavior.lookAhead(caster, definition, profile, notch);
        BlizzardStats stats = BlizzardStats.resolve(context.getProfile());
        if (!stats.isSupported()) return Price.DIAL;
        return EntityMagicConstruct.anyStandingAhead(overlaps(aimed(context, stats)), caster, definition.getId())
            ? Price.refused("message.uraltezauber.cast.occupied")
            : Price.DIAL;
    }
}
