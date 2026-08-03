package org.fentanylsolutions.uraltezauber.common.transportation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.github.bsideup.jabel.Desugar;

/**
 * Finds the nearest block-aligned space used by Wizardry's 1.12 Blink spell.
 *
 * <p>
 * This intentionally considers block collision only. The upstream spell can
 * teleport into liquids and does not reject a destination occupied by another
 * entity.
 * </p>
 */
public final class TeleportationSpace {

    public static Vec3 find(Entity entity, Vec3 destination) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(destination, "destination");
        World world = Objects.requireNonNull(entity.worldObj, "entity world");

        AxisAlignedBB box = entity.boundingBox.getOffsetBoundingBox(
            destination.xCoord - entity.posX,
            destination.yCoord - entity.posY,
            destination.zCoord - entity.posZ);
        List<BlockCoordinate> cuboid = coordinates(
            MathHelper.floor_double(box.minX),
            MathHelper.floor_double(box.minY),
            MathHelper.floor_double(box.minZ),
            MathHelper.floor_double(box.maxX),
            MathHelper.floor_double(box.maxY),
            MathHelper.floor_double(box.maxZ));

        if (cuboid.stream()
            .noneMatch(position -> collidesWithBlock(world, position))) {
            return destination;
        }

        double dx = box.maxX - box.minX;
        double dy = box.maxY - box.minY;
        double dz = box.maxZ - box.minZ;
        int nx = MathHelper.ceiling_double_int(dx) / 2;
        int px = MathHelper.ceiling_double_int(dx) - nx;
        int ny = MathHelper.ceiling_double_int(dy) / 2;
        int py = MathHelper.ceiling_double_int(dy) - ny;
        int nz = MathHelper.ceiling_double_int(dz) / 2;
        int pz = MathHelper.ceiling_double_int(dz) - nz;

        List<BlockCoordinate> nearby = coordinates(
            MathHelper.floor_double(box.minX) - 1,
            MathHelper.floor_double(box.minY) - 1,
            MathHelper.floor_double(box.minZ) - 1,
            MathHelper.floor_double(box.maxX) + 1,
            MathHelper.floor_double(box.maxY) + 1,
            MathHelper.floor_double(box.maxZ) + 1);
        List<BlockCoordinate> possiblePositions = new ArrayList<>(cuboid);

        while (!nearby.isEmpty()) {
            BlockCoordinate solid = nearby.remove(0);
            if (!collidesWithBlock(world, solid)) {
                continue;
            }
            removeNear(nearby, solid, nx, px, ny, py, nz, pz);
            removeNear(possiblePositions, solid, nx, px, ny, py, nz, pz);
        }

        return possiblePositions.stream()
            .min(Comparator.comparingDouble(position -> squareDistanceToCentre(destination, position)))
            .map(position -> Vec3.createVectorHelper(position.x + 0.5, position.y, position.z + 0.5))
            .orElse(null);
    }

    private static boolean collidesWithBlock(World world, BlockCoordinate position) {
        AxisAlignedBB block = AxisAlignedBB
            .getBoundingBox(position.x, position.y, position.z, position.x + 1, position.y + 1, position.z + 1);
        return !world.func_147461_a(block)
            .isEmpty();
    }

    private static void removeNear(List<BlockCoordinate> positions, BlockCoordinate solid, int nx, int px, int ny,
        int py, int nz, int pz) {
        Iterator<BlockCoordinate> iterator = positions.iterator();
        while (iterator.hasNext()) {
            BlockCoordinate position = iterator.next();
            if (position.x >= solid.x - nx && position.x <= solid.x + px
                && position.y >= solid.y - ny
                && position.y <= solid.y + py
                && position.z >= solid.z - nz
                && position.z <= solid.z + pz) {
                iterator.remove();
            }
        }
    }

    private static List<BlockCoordinate> coordinates(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        List<BlockCoordinate> positions = new ArrayList<>((maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1));
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    positions.add(new BlockCoordinate(x, y, z));
                }
            }
        }
        return positions;
    }

    private static double squareDistanceToCentre(Vec3 destination, BlockCoordinate position) {
        double dx = destination.xCoord - (position.x + 0.5);
        double dy = destination.yCoord - (position.y + 0.5);
        double dz = destination.zCoord - (position.z + 0.5);
        return dx * dx + dy * dy + dz * dz;
    }

    @Desugar
    private record BlockCoordinate(int x, int y, int z) {}

    private TeleportationSpace() {}
}
