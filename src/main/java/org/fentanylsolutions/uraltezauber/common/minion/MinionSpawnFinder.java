package org.fentanylsolutions.uraltezauber.common.minion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Finds visible floor spaces around a caster before a summoning spell commits.
 */
public final class MinionSpawnFinder {

    public static List<SpawnPosition> find(EntityLivingBase caster, int horizontalRange, int count) {
        if (horizontalRange < 0 || count <= 0) {
            return Collections.emptyList();
        }
        return find(caster.worldObj, caster, caster.posX, caster.boundingBox.minY, caster.posZ, horizontalRange, count);
    }

    public static List<SpawnPosition> find(World world, double x, double y, double z, int horizontalRange, int count) {
        if (world == null || horizontalRange < 0 || count <= 0) {
            return Collections.emptyList();
        }
        return find(world, null, x, y, z, horizontalRange, count);
    }

    private static List<SpawnPosition> find(World world, EntityLivingBase collisionExclusion, double originPositionX,
        double originPositionY, double originPositionZ, int horizontalRange, int count) {
        int originX = MathHelper.floor_double(originPositionX);
        int originY = MathHelper.floor_double(originPositionY);
        int originZ = MathHelper.floor_double(originPositionZ);
        int verticalRange = Math.max(1, horizontalRange * 2);
        Vec3 origin = Vec3.createVectorHelper(originPositionX, originPositionY + 0.5, originPositionZ);
        List<SpawnPosition> candidates = new ArrayList<>();

        for (int offsetX = -horizontalRange; offsetX <= horizontalRange; offsetX++) {
            for (int offsetZ = -horizontalRange; offsetZ <= horizontalRange; offsetZ++) {
                int x = originX + offsetX;
                int z = originZ + offsetZ;
                Integer y = nearestFloor(world, x, originY, z, verticalRange);
                if (y == null) {
                    continue;
                }
                Vec3 destination = Vec3.createVectorHelper(x + 0.5, y + 0.5, z + 0.5);
                Vec3 rayOrigin = Vec3.createVectorHelper(origin.xCoord, origin.yCoord, origin.zCoord);
                MovingObjectPosition obstruction = world.func_147447_a(rayOrigin, destination, false, true, false);
                if (obstruction == null) {
                    AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(x + 0.2, y, z + 0.2, x + 0.8, y + 1.8, z + 0.8);
                    if (world.checkNoEntityCollision(bounds) && hasCollisionSpace(world, collisionExclusion, bounds)
                        && !world.isAnyLiquid(bounds)) {
                        candidates.add(new SpawnPosition(x, y, z));
                    }
                }
            }
        }

        Collections.shuffle(candidates, world.rand);
        if (candidates.size() > count) {
            return new ArrayList<>(candidates.subList(0, count));
        }
        return candidates;
    }

    private static boolean hasCollisionSpace(World world, EntityLivingBase collisionExclusion, AxisAlignedBB bounds) {
        if (collisionExclusion != null) {
            return world.getCollidingBoundingBoxes(collisionExclusion, bounds)
                .isEmpty();
        }
        // 1.7's combined collision query dereferences its entity argument whenever a nearby entity exists.
        // Coordinate-only summons have no entity to exclude: query blocks and solid entity bodies separately.
        if (!world.func_147461_a(bounds)
            .isEmpty()) return false;
        for (Object object : world.getEntitiesWithinAABBExcludingEntity(null, bounds.expand(0.25, 0.25, 0.25))) {
            AxisAlignedBB body = ((Entity) object).getBoundingBox();
            if (body != null && body.intersectsWith(bounds)) return false;
        }
        return true;
    }

    private static Integer nearestFloor(World world, int x, int originY, int z, int range) {
        for (int distance = 0; distance <= range; distance++) {
            int down = originY - distance;
            if (isFloorSpace(world, x, down, z)) {
                return down;
            }
            if (distance > 0) {
                int up = originY + distance;
                if (isFloorSpace(world, x, up, z)) {
                    return up;
                }
            }
        }
        return null;
    }

    private static boolean isFloorSpace(World world, int x, int y, int z) {
        return y > 0 && y < world.getHeight() - 1
            && World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)
            && !world.getBlock(x, y, z)
                .getMaterial()
                .blocksMovement()
            && !world.getBlock(x, y + 1, z)
                .getMaterial()
                .blocksMovement();
    }

    public static final class SpawnPosition {

        private final int x;
        private final int y;
        private final int z;

        private SpawnPosition(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public int x() {
            return x;
        }

        public int y() {
            return y;
        }

        public int z() {
            return z;
        }
    }

    private MinionSpawnFinder() {}
}
