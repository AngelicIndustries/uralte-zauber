package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.common.entity.EntityMagicConstruct;
import industries.angelic.uraltezauber.common.entity.EntityTimedArea;

/** Check a ground-based timed area's spawn box without constructing an entity on every frame. */
final class AreaPlacement {

    private AreaPlacement() {}

    @SuppressWarnings("unchecked")
    static boolean occupied(SpellCastContext context, Class<? extends EntityTimedArea> type, Vec3 at, double radius,
        double height) {
        // Entity.setSize stores the width as a float.
        double half = (float) radius;
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            at.xCoord - half,
            at.yCoord,
            at.zCoord - half,
            at.xCoord + half,
            at.yCoord + height,
            at.zCoord + half);
        List<? extends EntityMagicConstruct> others = context.getWorld()
            .getEntitiesWithinAABB(type, box);
        return context.getCaster() instanceof EntityPlayer player && EntityMagicConstruct.anyStandingAhead(
            others,
            player,
            context.getProfile()
                .getDefinition()
                .getId());
    }

    /** Rain and hail travel forward from above a point three blocks back toward their caster. */
    static Vec3 rainOrigin(SpellCastContext context, double x, double y, double z) {
        double dx = context.hasCaster() ? context.requireCaster().posX - x : -context.getDirection().xCoord;
        double dz = context.hasCaster() ? context.requireCaster().posZ - z : -context.getDirection().zCoord;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > 0) {
            x += dx / distance * 3;
            z += dz / distance * 3;
        }
        return Vec3.createVectorHelper(x, y + 5, z);
    }
}
