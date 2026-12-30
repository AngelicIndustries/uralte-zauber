package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Facing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.protection.SpellBlockDamage;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.spell.CobwebsStats;
import industries.angelic.uraltezauber.common.tile.TileEntityVanishingCobweb;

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

    /** Air somewhere in its sphere to spin a web in, and on the server, leave to change blocks. */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        CobwebsStats stats = CobwebsStats.resolve(context.getProfile());
        if (!stats.isSupported()) return null;
        World world = context.getWorld();
        int webs = visitSphere(
            hit.blockX + Facing.offsetsXForSide[hit.sideHit],
            hit.blockY + Facing.offsetsYForSide[hit.sideHit],
            hit.blockZ + Facing.offsetsZForSide[hit.sideHit],
            stats.getEffectRadius(),
            1,
            (x, y, z) -> canWeb(world, x, y, z));
        if (webs == 0) return "message.uraltezauber.cast.no_room";
        return world.isRemote || SpellBlockDamage.isAllowed(context.getOwner(), world) ? null
            : "message.uraltezauber.cast.no_block_changes";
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
        return visitSphere(centerX, centerY, centerZ, radius, Integer.MAX_VALUE, visitor);
    }

    /** Counts the blocks in the sphere {@code visitor} accepts, stopping once {@code limit} have been. */
    static int visitSphere(int centerX, int centerY, int centerZ, double radius, int limit, BlockVisitor visitor) {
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
                        && visitor.visit(centerX + xOffset, centerY + yOffset, centerZ + zOffset)
                        && ++placed >= limit) {
                        return placed;
                    }
                }
            }
        }
        return placed;
    }

    private static boolean placeWeb(SpellCastContext context, int x, int y, int z, int side, int durationTicks) {
        World world = context.getWorld();
        if (!canWeb(world, x, y, z)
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

    /** Whether a web may be spun at this block: loaded air within the world's height. */
    private static boolean canWeb(World world, int x, int y, int z) {
        return y >= 0 && y < world.getHeight() && world.blockExists(x, y, z) && world.isAirBlock(x, y, z);
    }

    @FunctionalInterface
    interface BlockVisitor {

        boolean visit(int x, int y, int z);
    }
}
