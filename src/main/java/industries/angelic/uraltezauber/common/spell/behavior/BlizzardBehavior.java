package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.entity.EntityBlizzard;
import industries.angelic.uraltezauber.common.spell.BlizzardStats;

/** Official block-ray placement for the freely suspended Blizzard construct. */
public final class BlizzardBehavior implements SpellBehavior {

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
    @SuppressWarnings("unchecked")
    public boolean cast(SpellCastContext context) {
        BlizzardStats stats = BlizzardStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }
        SpellRayTrace trace = RayCasting.traceBlocks(context.getOrigin(), stats.getRange(), false, false);
        MovingObjectPosition hit = trace.getHit();
        Vec3 position = hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? hit.hitVec
            : trace.getEnd();
        World world = context.getWorld();
        EntityBlizzard blizzard = new EntityBlizzard(
            world,
            context.getOwner(),
            position.xCoord,
            position.yCoord,
            position.zCoord,
            stats);
        List<EntityBlizzard> overlaps = world.getEntitiesWithinAABB(EntityBlizzard.class, blizzard.boundingBox);
        if (industries.angelic.uraltezauber.common.entity.EntityMagicConstruct.anyStanding(overlaps)
            || !world.spawnEntityInWorld(blizzard)) {
            return false;
        }
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }
}
