package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.item.ModItems;

public final class BlockCrystalOre extends Block {

    private final Random experienceRandom = new Random();

    BlockCrystalOre() {
        super(Material.rock);
        setBlockName("uraltezauber.crystal_ore");
        setBlockTextureName("uraltezauber:crystal_ore");
        setCreativeTab(CreativeTabs.tabBlock);
        setHardness(3.0F);
        setResistance(5.0F);
        setStepSound(Block.soundTypeStone);
        setHarvestLevel("pickaxe", 2);
    }

    @Override
    public Item getItemDropped(int metadata, Random random, int fortune) {
        return ModItems.MAGIC_CRYSTAL;
    }

    @Override
    public int quantityDropped(Random random) {
        return random.nextInt(3) + 1;
    }

    @Override
    public int quantityDroppedWithBonus(int fortune, Random random) {
        if (fortune <= 0) {
            return quantityDropped(random);
        }
        int multiplier = random.nextInt(fortune + 2) - 1;
        return quantityDropped(random) * (Math.max(0, multiplier) + 1);
    }

    @Override
    public int getExpDrop(IBlockAccess world, int metadata, int fortune) {
        Random random = world instanceof World actualWorld ? actualWorld.rand : experienceRandom;
        return MathHelper.getRandomIntegerInRange(random, 1, 4);
    }
}
