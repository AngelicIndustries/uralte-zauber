package org.fentanylsolutions.uraltezauber.common.block;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.world.World;

public final class ItemBlockCrystalFlower extends ItemBlock {

    public ItemBlockCrystalFlower(Block block) {
        super(block);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.getBlock(x, y, z) != Blocks.flower_pot) {
            return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        }
        TileEntity tileEntity = world.getTileEntity(x, y, z);
        if (!(tileEntity instanceof TileEntityFlowerPot flowerPot)
            || flowerPot.getFlowerPotItem() != null && flowerPot.getFlowerPotItem() != Item.getItemById(0)) {
            return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        }
        if (!world.isRemote) {
            if (!player.capabilities.isCreativeMode) {
                stack.stackSize--;
            }
            world.setBlock(x, y, z, ModBlocks.CRYSTAL_FLOWER_POT, 0, 3);
        }
        return true;
    }
}
