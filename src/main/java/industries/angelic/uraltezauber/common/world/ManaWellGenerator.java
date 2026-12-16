package industries.angelic.uraltezauber.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFlower;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;

import cpw.mods.fml.common.IWorldGenerator;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.config.WorldgenConfig;

/** A single gem on a low stone plinth. Leave occupied, uneven and flooded sites alone. */
public final class ManaWellGenerator implements IWorldGenerator {

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator,
        IChunkProvider provider) {
        if (world.provider.dimensionId != 0 || WorldgenConfig.manaWellChance <= 0
            || random.nextInt(WorldgenConfig.manaWellChance) != 0) return;
        int x = chunkX * 16 + 4 + random.nextInt(8);
        int z = chunkZ * 16 + 4 + random.nextInt(8);
        place(world, x, world.getTopSolidOrLiquidBlock(x, z), z, true);
    }

    public static boolean placeFromCommand(World world, int x, int y, int z) {
        return place(world, x, y, z, false);
    }

    private static boolean clearable(World world, int x, int y, int z) {
        if (world.isAirBlock(x, y, z)) return true;
        Block block = world.getBlock(x, y, z);
        if (block.getMaterial()
            .isLiquid() || world.getTileEntity(x, y, z) != null) return false;
        return block.isReplaceable(world, x, y, z) || block instanceof BlockFlower || block == Blocks.double_plant;
    }

    private static boolean suitable(World world, int x, int y, int z, boolean natural) {
        Block soil = world.getBlock(x, y - 1, z);
        if (!natural) {
            return !world.isAirBlock(x, y - 1, z) && !soil.getMaterial()
                .isLiquid() && clearable(world, x, y, z) && clearable(world, x, y + 1, z);
        }
        if (soil != Blocks.grass && soil != Blocks.dirt
            && soil != Blocks.stone
            && soil != Blocks.sand
            && soil != Blocks.gravel) return false;
        Block at = world.getBlock(x, y, z);
        return (at == Blocks.air || at == Blocks.tallgrass || at == Blocks.snow_layer) && world.isAirBlock(x, y + 1, z);
    }

    /** Check the whole footprint before clearing any plants. The stairs face up towards the gem. */
    private static boolean place(World world, int x, int y, int z, boolean natural) {
        if (y < 1 || y >= world.getActualHeight() - 2) return false;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.abs(dx) + Math.abs(dz) == 4) continue;
            if (!suitable(world, x + dx, y, z + dz, natural)) return false;
        }
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int ax = Math.abs(dx), az = Math.abs(dz);
            if (ax + az == 4) continue;
            // Placing the base with flag 2 won't notify the top half of a double plant.
            if (!natural && !world.isAirBlock(x + dx, y + 1, z + dz))
                world.setBlock(x + dx, y + 1, z + dz, Blocks.air, 0, 2);
            if (ax < 2 && az < 2) {
                world.setBlock(x + dx, y, z + dz, Blocks.stonebrick, ax + az == 2 ? 3 : 0, 2);
            } else if (ax + az == 2) {
                int facing = dx < 0 ? 0 : dx > 0 ? 1 : dz < 0 ? 2 : 3;
                world.setBlock(x + dx, y, z + dz, Blocks.stone_brick_stairs, facing, 2);
            } else if (ax + az == 3) {
                world.setBlock(x + dx, y, z + dz, Blocks.stone_slab, 5, 2);
            }
        }
        return world.setBlock(x, y + 1, z, ModBlocks.MANA_WELL, 0, 2);
    }
}
