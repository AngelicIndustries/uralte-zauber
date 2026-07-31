package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.BlockFlowerPot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockCrystalFlowerPot extends BlockFlowerPot {

    BlockCrystalFlowerPot() {
        setBlockName("uraltezauber.crystal_flower_pot");
        setBlockTextureName("minecraft:flower_pot");
        setLightLevel(0.4F);
        setTickRandomly(true);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityFlowerPot(Item.getItemFromBlock(ModBlocks.CRYSTAL_FLOWER), 0);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }

        ItemStack flower = new ItemStack(ModBlocks.CRYSTAL_FLOWER);
        if (player.getCurrentEquippedItem() == null) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, flower);
        } else if (!player.inventory.addItemStackToInventory(flower)) {
            player.dropPlayerItemWithRandomChoice(flower, false);
        }
        world.setBlock(x, y, z, Blocks.flower_pot, 0, 3);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (!random.nextBoolean()) {
            return;
        }
        UralteZauber.proxy.spawnCrystalFlowerSparkle(
            world,
            x + 0.3 + random.nextDouble() * 0.4,
            y + 0.6 + random.nextDouble() * 0.3,
            z + 0.3 + random.nextDouble() * 0.4,
            0.5F + random.nextFloat() / 2,
            0.5F + random.nextFloat() / 2,
            0.5F + random.nextFloat() / 2,
            20 + random.nextInt(10));
    }
}
