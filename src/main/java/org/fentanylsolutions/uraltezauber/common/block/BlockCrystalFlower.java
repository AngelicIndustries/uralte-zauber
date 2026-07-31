package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockCrystalFlower extends BlockBush {

    BlockCrystalFlower() {
        setBlockName("uraltezauber.crystal_flower");
        setBlockTextureName("uraltezauber:crystal_flower");
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(0);
        setLightLevel(0.5F);
        setTickRandomly(true);
        setStepSound(Block.soundTypeGrass);
        setBlockBounds(0.3F, 0, 0.3F, 0.7F, 0.6F, 0.7F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (!random.nextBoolean()) {
            return;
        }
        UralteZauber.proxy.spawnCrystalFlowerSparkle(
            world,
            x + random.nextDouble(),
            y + random.nextDouble() / 2 + 0.5,
            z + random.nextDouble(),
            0.5F + random.nextFloat() / 2,
            0.5F + random.nextFloat() / 2,
            0.5F + random.nextFloat() / 2,
            20 + random.nextInt(10));
    }
}
