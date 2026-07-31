package org.fentanylsolutions.uraltezauber.common.world;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.world.CrystalFlowerGenerationRules.Settings;
import org.fentanylsolutions.uraltezauber.config.WorldgenConfig;

import cpw.mods.fml.common.IWorldGenerator;

public final class CrystalFlowerWorldGenerator implements IWorldGenerator {

    public static final CrystalFlowerWorldGenerator INSTANCE = new CrystalFlowerWorldGenerator();

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
        IChunkProvider chunkProvider) {
        int dimensionId = world.provider.dimensionId;
        if (!WorldgenConfig.generateCrystalFlowers || !CrystalFlowerGenerationRules.isDimensionEnabled(dimensionId)) {
            return;
        }

        int maximumPatches = CrystalFlowerGenerationRules.maximumPatches(dimensionId);
        int maximumAttempts = CrystalFlowerGenerationRules.maximumAttempts(dimensionId);
        for (int patch = 0; patch < maximumPatches; patch++) {
            int anchorX = 8 + chunkX * 16 + random.nextInt(16);
            int anchorZ = 8 + chunkZ * 16 + random.nextInt(16);
            Settings anchorSettings = CrystalFlowerGenerationRules
                .resolve(dimensionId, world.getBiomeGenForCoords(anchorX, anchorZ));
            if (anchorSettings == null || patch >= anchorSettings.patches) {
                continue;
            }
            int anchorY = anchorSettings.minimumY + random.nextInt(anchorSettings.maximumY - anchorSettings.minimumY);

            for (int attempt = 0; attempt < maximumAttempts; attempt++) {
                int x = anchorX + random.nextInt(8) - random.nextInt(8);
                int y = anchorY + random.nextInt(4) - random.nextInt(4);
                int z = anchorZ + random.nextInt(8) - random.nextInt(8);
                BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
                Settings settings = CrystalFlowerGenerationRules.resolve(dimensionId, biome);
                if (settings == null || patch >= settings.patches
                    || attempt >= settings.attempts
                    || y < settings.minimumY
                    || y >= settings.maximumY
                    || !world.blockExists(x, y, z)
                    || !world.isAirBlock(x, y, z)
                    || world.provider.isHellWorld && y >= 127
                    || !ModBlocks.CRYSTAL_FLOWER.canBlockStay(world, x, y, z)) {
                    continue;
                }
                world.setBlock(x, y, z, ModBlocks.CRYSTAL_FLOWER, 0, 2);
            }
        }
    }

    private CrystalFlowerWorldGenerator() {}
}
