package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.IFluidBlock;

/** Resolves configured Forge fluids intersecting an entity bounding box. */
final class ConfiguredFluidMatcher {

    static String findIntersecting(World world, AxisAlignedBB bounds, String[] configuredNames) {
        if (world == null || bounds == null || configuredNames == null || configuredNames.length == 0) {
            return null;
        }
        AxisAlignedBB sample = bounds.contract(0.001, 0.001, 0.001);
        int minimumX = MathHelper.floor_double(sample.minX);
        int maximumX = MathHelper.floor_double(sample.maxX);
        int minimumY = MathHelper.floor_double(sample.minY);
        int maximumY = MathHelper.floor_double(sample.maxY);
        int minimumZ = MathHelper.floor_double(sample.minZ);
        int maximumZ = MathHelper.floor_double(sample.maxZ);
        for (int x = minimumX; x <= maximumX; x++) {
            for (int y = minimumY; y <= maximumY; y++) {
                for (int z = minimumZ; z <= maximumZ; z++) {
                    Block block = world.getBlock(x, y, z);
                    Fluid fluid = fluidForBlock(block);
                    String fluidName = FluidRegistry.getFluidName(fluid);
                    if (matches(fluidName, configuredNames) && intersectsFluid(world, sample, block, x, y, z)) {
                        return fluidName;
                    }
                }
            }
        }
        return null;
    }

    static boolean matches(String fluidName, String[] configuredNames) {
        if (fluidName == null || configuredNames == null) {
            return false;
        }
        String normalizedFluid = fluidName.toLowerCase(Locale.ROOT);
        for (String configuredName : configuredNames) {
            if (configuredName != null && normalizedFluid.equals(
                configuredName.trim()
                    .toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    static Fluid fluidForBlock(Block block) {
        if (block == Blocks.water || block == Blocks.flowing_water) {
            return FluidRegistry.WATER;
        }
        if (block == Blocks.lava || block == Blocks.flowing_lava) {
            return FluidRegistry.LAVA;
        }
        return FluidRegistry.lookupFluidForBlock(block);
    }

    private static boolean intersectsFluid(World world, AxisAlignedBB bounds, Block block, int x, int y, int z) {
        double minimumFluidY = y;
        double maximumFluidY = y + 1;
        if (block instanceof IFluidBlock fluidBlock) {
            float filled = fluidBlock.getFilledPercentage(world, x, y, z);
            if (filled >= 0) {
                maximumFluidY = y + Math.min(1, filled);
            } else {
                minimumFluidY = y + 1 + Math.max(-1, filled);
            }
        } else if (block instanceof BlockLiquid) {
            maximumFluidY = y + 1 - BlockLiquid.getLiquidHeightPercent(world.getBlockMetadata(x, y, z));
        }
        return bounds.maxY > minimumFluidY && bounds.minY < maximumFluidY;
    }

    private ConfiguredFluidMatcher() {}
}
