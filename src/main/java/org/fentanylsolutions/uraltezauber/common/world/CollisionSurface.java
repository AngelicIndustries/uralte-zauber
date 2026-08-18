package org.fentanylsolutions.uraltezauber.common.world;

import net.minecraft.block.Block;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Collision-height queries for entities and decals anchored to block surfaces. */
public final class CollisionSurface {

    private static final double SURFACE_EPSILON = 1D / 1024;
    private static final int MAX_COLLISION_OVERHANG = 2;

    public static Double topOfBlock(World world, int x, int y, int z) {
        AxisAlignedBB collision = collisionBounds(world, x, y, z);
        return collision == null ? null : collision.maxY;
    }

    /** Whether a collision surface passes through this exact world-space point. */
    public static boolean supportsPoint(World world, double x, double surfaceY, double z) {
        int highestPossibleSupport = MathHelper.floor_double(surfaceY - SURFACE_EPSILON);
        int blockX = MathHelper.floor_double(x);
        int blockZ = MathHelper.floor_double(z);
        for (int candidateX = blockX - 1; candidateX <= blockX; candidateX++) {
            for (int candidateZ = blockZ - 1; candidateZ <= blockZ; candidateZ++) {
                for (int candidateY = highestPossibleSupport; candidateY
                    >= highestPossibleSupport - MAX_COLLISION_OVERHANG; candidateY--) {
                    AxisAlignedBB collision = collisionBounds(world, candidateX, candidateY, candidateZ);
                    if (isSurfacePoint(collision, x, surfaceY, z)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isSurfacePoint(AxisAlignedBB collision, double x, double surfaceY, double z) {
        return collision != null && Math.abs(collision.maxY - surfaceY) <= SURFACE_EPSILON
            && x >= collision.minX - SURFACE_EPSILON
            && x <= collision.maxX + SURFACE_EPSILON
            && z >= collision.minZ - SURFACE_EPSILON
            && z <= collision.maxZ + SURFACE_EPSILON;
    }

    private static AxisAlignedBB collisionBounds(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block == null || !block.getMaterial()
            .blocksMovement()) {
            return null;
        }
        block.setBlockBoundsBasedOnState(world, x, y, z);
        return block.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    private CollisionSurface() {}
}
