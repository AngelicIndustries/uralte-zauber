package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.entity.EntitySigil;
import industries.angelic.uraltezauber.common.protection.SpellProtections;

/** Shared official floor placement and overlap rules for permanent sigils. */
public abstract class SigilBehavior extends RaySpellBehavior {

    /** As tall as an {@link EntitySigil} makes itself. */
    private static final float SIGIL_HEIGHT = 0.2F;

    @Override
    protected final boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    protected final boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!onSolidTop(context.getWorld(), hit) || !SpellProtections
            .canEditBlock(context.getOwner(), context.getWorld(), hit.blockX, hit.blockY, hit.blockZ)) {
            return false;
        }
        EntitySigil sigil = createSigil(context, hit);
        if (sigil == null) {
            return false;
        }
        List overlaps = context.getWorld()
            .getEntitiesWithinAABB(getSigilClass(), sigil.boundingBox);
        return overlaps.isEmpty() && context.getWorld()
            .spawnEntityInWorld(sigil);
    }

    /**
     * The top of a block solid on top, clear of a sigil of its kind. Whether the place is protected is left to the
     * cast, as only the server knows it.
     */
    @Override
    protected final String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!onSolidTop(context.getWorld(), hit)) return "message.uraltezauber.cast.top_face";
        double radius = footprintRadius(context);
        if (radius <= 0 || hit.hitVec == null) return null;
        // The box the sigil's entity would take, sized and placed as it sizes and places itself
        float half = (float) (radius * 2) / 2.0F;
        AxisAlignedBB footprint = AxisAlignedBB.getBoundingBox(
            hit.hitVec.xCoord - half,
            hit.hitVec.yCoord,
            hit.hitVec.zCoord - half,
            hit.hitVec.xCoord + half,
            hit.hitVec.yCoord + SIGIL_HEIGHT,
            hit.hitVec.zCoord + half);
        return context.getWorld()
            .getEntitiesWithinAABB(getSigilClass(), footprint)
            .isEmpty() ? null : "message.uraltezauber.cast.sigil_overlap";
    }

    /** A sigil lies only on the top face of a block solid on top. */
    private static boolean onSolidTop(World world, MovingObjectPosition hit) {
        return hit.sideHit == ForgeDirection.UP.ordinal()
            && world.isSideSolid(hit.blockX, hit.blockY, hit.blockZ, ForgeDirection.UP);
    }

    protected abstract EntitySigil createSigil(SpellCastContext context, MovingObjectPosition hit);

    /**
     * The effect radius of the sigil {@link #createSigil} would make in this context, which sets its footprint; 0 when
     * it would make none.
     */
    protected abstract double footprintRadius(SpellCastContext context);

    protected abstract Class<? extends EntitySigil> getSigilClass();

    protected abstract String getCastSound();

    @Override
    protected final boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected final boolean ignoreUncollidables() {
        return false;
    }

    @Override
    protected final boolean blocksOnly() {
        return true;
    }

    @Override
    protected final void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, getCastSound(), 1, 1);
    }
}
