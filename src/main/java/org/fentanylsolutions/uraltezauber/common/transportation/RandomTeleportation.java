package org.fentanylsolutions.uraltezauber.common.transportation;

import java.util.Objects;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Finds a nearby loaded floor and moves a living entity there without placing
 * any part of its current collision box inside blocks, liquids, or creatures.
 */
public final class RandomTeleportation {

    /** Covers the official 8-708 block master-tier teleport forfeit with headroom. */
    public static final double MAXIMUM_SUPPORTED_DISTANCE = 1024;

    public static boolean teleport(EntityLivingBase entity, double minimumDistance, double maximumDistance,
        double distanceMultiplier) {
        Objects.requireNonNull(entity, "entity");
        World world = Objects.requireNonNull(entity.worldObj, "entity world");
        if (world.isRemote || !isSupported(minimumDistance, maximumDistance, distanceMultiplier)) {
            return false;
        }

        double distance = selectDistance(minimumDistance, maximumDistance, distanceMultiplier, world.rand.nextDouble());
        double angle = world.rand.nextFloat() * Math.PI * 2;
        int x = MathHelper.floor_double(entity.posX + Math.sin(angle) * distance);
        int z = MathHelper.floor_double(entity.posZ - Math.cos(angle) * distance);
        Double y = nearestSafeFloor(
            entity,
            x,
            MathHelper.floor_double(entity.posY),
            z,
            MathHelper.floor_double(distance));
        if (y == null) {
            return false;
        }

        entity.setPositionAndUpdate(x + 0.5, y, z + 0.5);
        return true;
    }

    public static boolean isSupported(double minimumDistance, double maximumDistance, double distanceMultiplier) {
        return Double.isFinite(minimumDistance) && Double.isFinite(maximumDistance)
            && Double.isFinite(distanceMultiplier)
            && minimumDistance >= 0
            && maximumDistance >= minimumDistance
            && distanceMultiplier >= 0
            && maximumDistance * distanceMultiplier <= MAXIMUM_SUPPORTED_DISTANCE;
    }

    static double selectDistance(double minimumDistance, double maximumDistance, double distanceMultiplier,
        double roll) {
        if (!isSupported(minimumDistance, maximumDistance, distanceMultiplier) || !Double.isFinite(roll)
            || roll < 0
            || roll > 1) {
            throw new IllegalArgumentException("Unsupported random teleport distance");
        }
        return (minimumDistance + roll * (maximumDistance - minimumDistance)) * distanceMultiplier;
    }

    private static Double nearestSafeFloor(EntityLivingBase entity, int x, int originY, int z, int range) {
        World world = entity.worldObj;
        if (!world.blockExists(x, Math.max(0, Math.min(world.getHeight() - 1, originY)), z)) {
            return null;
        }
        for (int distance = 0; distance <= range; distance++) {
            Double below = safeFloorTop(entity, x, originY - distance, z);
            if (below != null) {
                return below;
            }
            if (distance > 0) {
                Double above = safeFloorTop(entity, x, originY + distance, z);
                if (above != null) {
                    return above;
                }
            }
        }
        return null;
    }

    private static Double safeFloorTop(EntityLivingBase entity, int x, int y, int z) {
        World world = entity.worldObj;
        if (y < 0 || y >= world.getHeight()) {
            return null;
        }
        Block block = world.getBlock(x, y, z);
        AxisAlignedBB floor = block.getCollisionBoundingBoxFromPool(world, x, y, z);
        if (floor == null) {
            return null;
        }

        double destinationX = x + 0.5;
        double destinationY = floor.maxY;
        double destinationZ = z + 0.5;
        AxisAlignedBB bounds = entity.boundingBox
            .getOffsetBoundingBox(destinationX - entity.posX, destinationY - entity.posY, destinationZ - entity.posZ);
        if (bounds.minY < 0 || bounds.maxY > world.getHeight()) {
            return null;
        }
        return world.getCollidingBoundingBoxes(entity, bounds)
            .isEmpty() && world.checkNoEntityCollision(bounds, entity)
            && !world.isAnyLiquid(bounds) ? destinationY : null;
    }

    private RandomTeleportation() {}
}
