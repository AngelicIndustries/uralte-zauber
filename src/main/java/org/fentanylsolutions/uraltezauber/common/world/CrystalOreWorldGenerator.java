package org.fentanylsolutions.uraltezauber.common.world;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.WorldGenMinable;

import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.config.WorldgenConfig;

import cpw.mods.fml.common.IWorldGenerator;

public final class CrystalOreWorldGenerator implements IWorldGenerator {

    public static final CrystalOreWorldGenerator INSTANCE = new CrystalOreWorldGenerator();

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
        IChunkProvider chunkProvider) {
        if (!WorldgenConfig.generateCrystalOre || !isDimensionEnabled(world.provider.dimensionId)) {
            return;
        }

        int minimumY = normalizedMinimumY();
        int heightRange = normalizedMaximumY() - minimumY;
        WorldGenMinable generator = new WorldGenMinable(ModBlocks.CRYSTAL_ORE, WorldgenConfig.crystalOreVeinSize);
        for (int attempt = 0; attempt < WorldgenConfig.crystalOreVeinsPerChunk; attempt++) {
            int x = chunkX * 16 + random.nextInt(16);
            int y = minimumY + random.nextInt(heightRange);
            int z = chunkZ * 16 + random.nextInt(16);
            generator.generate(world, random, x, y, z);
        }
    }

    static boolean isDimensionEnabled(int dimensionId) {
        if (WorldgenConfig.crystalOreDimensions == null) {
            return false;
        }
        for (int configuredDimension : WorldgenConfig.crystalOreDimensions) {
            if (configuredDimension == dimensionId) {
                return true;
            }
        }
        return false;
    }

    static int normalizedMinimumY() {
        return Math.max(0, Math.min(255, WorldgenConfig.crystalOreMinimumY));
    }

    static int normalizedMaximumY() {
        int minimumY = normalizedMinimumY();
        return Math.max(minimumY + 1, Math.min(256, WorldgenConfig.crystalOreMaximumY));
    }

    private CrystalOreWorldGenerator() {}
}
