package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Facing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.spell.CobwebsStats;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityVanishingCobweb;

/** Official block-targeted sphere of temporary, slowing cobwebs. */
public final class CobwebsBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.cobwebs";

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        CobwebsStats stats = CobwebsStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }
        int centerX = hit.blockX + Facing.offsetsXForSide[hit.sideHit];
        int centerY = hit.blockY + Facing.offsetsYForSide[hit.sideHit];
        int centerZ = hit.blockZ + Facing.offsetsZForSide[hit.sideHit];
        int placed = visitSphere(
            centerX,
            centerY,
            centerZ,
            stats.getEffectRadius(),
            (x, y, z) -> placeWeb(context, x, y, z, hit.sideHit, stats.getDurationTicks()));
        return placed > 0;
    }

    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
    }

    static int visitSphere(int centerX, int centerY, int centerZ, double radius, BlockVisitor visitor) {
        if (visitor == null || !Double.isFinite(radius) || radius < 0 || radius > CobwebsStats.MAX_EFFECT_RADIUS) {
            return 0;
        }
        int bound = (int) radius;
        double radiusSquared = radius * radius;
        int placed = 0;
        for (int xOffset = -bound; xOffset <= bound; xOffset++) {
            for (int yOffset = -bound; yOffset <= bound; yOffset++) {
                for (int zOffset = -bound; zOffset <= bound; zOffset++) {
                    if (xOffset * xOffset + yOffset * yOffset + zOffset * zOffset <= radiusSquared
                        && visitor.visit(centerX + xOffset, centerY + yOffset, centerZ + zOffset)) {
                        placed++;
                    }
                }
            }
        }
        return placed;
    }

    private static boolean placeWeb(SpellCastContext context, int x, int y, int z, int side, int durationTicks) {
        World world = context.getWorld();
        if (y < 0 || y >= world.getHeight()
            || !world.blockExists(x, y, z)
            || !world.isAirBlock(x, y, z)
            || !SpellBlockPlacement.place(context.getOrigin(), x, y, z, side, ModBlocks.VANISHING_COBWEB, 0)) {
            return false;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityVanishingCobweb cobweb)) {
            if (world.getBlock(x, y, z) == ModBlocks.VANISHING_COBWEB) {
                world.setBlockToAir(x, y, z);
            }
            return false;
        }
        cobweb.initialize(durationTicks);
        return true;
    }

    @FunctionalInterface
    interface BlockVisitor {

        boolean visit(int x, int y, int z);
    }
}
