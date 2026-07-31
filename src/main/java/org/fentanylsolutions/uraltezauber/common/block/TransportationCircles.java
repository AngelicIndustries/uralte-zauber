package org.fentanylsolutions.uraltezauber.common.block;

import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;

final class TransportationCircles {

    static Center findComplete(IBlockAccess world, int stoneX, int y, int stoneZ) {
        return findComplete(from(world), stoneX, y, stoneZ);
    }

    static Center findComplete(CellLookup lookup, int stoneX, int y, int stoneZ) {
        for (int xOffset = -1; xOffset <= 1; xOffset++) {
            for (int zOffset = -1; zOffset <= 1; zOffset++) {
                Center centre = new Center(stoneX + xOffset, y, stoneZ + zOffset);
                if (isComplete(lookup, centre.x, centre.y, centre.z)) {
                    return centre;
                }
            }
        }
        return null;
    }

    static Center findMostLikely(IBlockAccess world, int stoneX, int y, int stoneZ) {
        return findMostLikely(from(world), stoneX, y, stoneZ);
    }

    static boolean isComplete(IBlockAccess world, int centreX, int y, int centreZ) {
        return isComplete(from(world), centreX, y, centreZ);
    }

    static Center findMostLikely(CellLookup lookup, int stoneX, int y, int stoneZ) {
        int bestCompleteness = 0;
        Center best = null;
        for (int xOffset = -1; xOffset <= 1; xOffset++) {
            for (int zOffset = -1; zOffset <= 1; zOffset++) {
                if (xOffset == 0 && zOffset == 0) {
                    continue;
                }
                Center centre = new Center(stoneX + xOffset, y, stoneZ + zOffset);
                int completeness = completeness(lookup, centre.x, centre.y, centre.z);
                if (completeness > bestCompleteness) {
                    bestCompleteness = completeness;
                    best = centre;
                }
            }
        }
        return best;
    }

    static boolean isComplete(CellLookup lookup, int centreX, int y, int centreZ) {
        if (lookup.blocksMovement(centreX, y, centreZ) || lookup.blocksMovement(centreX, y + 1, centreZ)) {
            return false;
        }
        return completeness(lookup, centreX, y, centreZ) == 8;
    }

    private static int completeness(CellLookup lookup, int centreX, int y, int centreZ) {
        int result = 0;
        for (int xOffset = -1; xOffset <= 1; xOffset++) {
            for (int zOffset = -1; zOffset <= 1; zOffset++) {
                if (xOffset != 0 || zOffset != 0) {
                    if (lookup.isTransportationStone(centreX + xOffset, y, centreZ + zOffset)) {
                        result++;
                    }
                }
            }
        }
        return result;
    }

    private static CellLookup from(IBlockAccess world) {
        return new CellLookup() {

            @Override
            public boolean isTransportationStone(int x, int y, int z) {
                return world.getBlock(x, y, z) == ModBlocks.TRANSPORTATION_STONE;
            }

            @Override
            public boolean blocksMovement(int x, int y, int z) {
                Material material = world.getBlock(x, y, z)
                    .getMaterial();
                return material.blocksMovement();
            }
        };
    }

    interface CellLookup {

        boolean isTransportationStone(int x, int y, int z);

        boolean blocksMovement(int x, int y, int z);
    }

    static final class Center {

        final int x;
        final int y;
        final int z;

        Center(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private TransportationCircles() {}
}
