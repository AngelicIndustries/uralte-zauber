package industries.angelic.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.cleanroommc.modularui.factory.GuiFactories;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;

public final class BlockArcaneWorkbench extends BlockContainer {

    // Keep the old UI available for development while assembly moves into the world.
    private static final boolean LEGACY_UI = false;
    private final Random dropRandom = new Random();
    private IIcon topIcon;
    private IIcon sideIcon;
    private IIcon bottomIcon;

    BlockArcaneWorkbench() {
        super(Material.rock);
        setBlockName("uraltezauber.arcane_workbench");
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(5.0F);
        setResistance(10.0F);
        setStepSound(Block.soundTypeStone);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.75F, 1.0F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityArcaneWorkbench();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityArcaneWorkbench workbench)) {
            return false;
        }
        if (!LEGACY_UI) {
            workbench.assembly.use(player, hitX, hitZ);
            return true;
        }
        if (world.isRemote) {
            return true;
        }
        if (!workbench.canPlayerUse(player)) {
            return false;
        }
        GuiFactories.tileEntity()
            .open(player, workbench);
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int metadata) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityArcaneWorkbench workbench) {
            if (!world.isRemote) {
                for (int i = 0; i < 4; i++) {
                    ItemStack stack = workbench.assembly.item(i);
                    if (stack != null)
                        world.spawnEntityInWorld(new EntityItem(world, x + .5, y + .8, z + .5, stack.copy()));
                }
            }
            dropInventory(world, x, y, z, workbench);
        }
        super.breakBlock(world, x, y, z, block, metadata);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        if (side == 1) {
            return topIcon;
        }
        if (side == 0) {
            return bottomIcon;
        }
        return sideIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        topIcon = register.registerIcon("uraltezauber:arcane_workbench_top");
        sideIcon = register.registerIcon("uraltezauber:arcane_workbench_side");
        bottomIcon = register.registerIcon("uraltezauber:arcane_workbench_bottom");
    }

    private void dropInventory(World world, int x, int y, int z, TileEntityArcaneWorkbench workbench) {
        if (world.isRemote) {
            return;
        }
        for (int slot = 0; slot < workbench.getSizeInventory(); slot++) {
            ItemStack remaining = workbench.getStackInSlot(slot);
            if (remaining == null) {
                continue;
            }
            float offsetX = dropRandom.nextFloat() * 0.8F + 0.1F;
            float offsetY = dropRandom.nextFloat() * 0.8F + 0.1F;
            float offsetZ = dropRandom.nextFloat() * 0.8F + 0.1F;
            while (remaining.stackSize > 0) {
                int amount = dropRandom.nextInt(21) + 10;
                amount = Math.min(amount, remaining.stackSize);
                remaining.stackSize -= amount;
                ItemStack dropped = remaining.copy();
                dropped.stackSize = amount;
                EntityItem entity = new EntityItem(world, x + offsetX, y + offsetY, z + offsetZ, dropped);
                entity.motionX = dropRandom.nextGaussian() * 0.05;
                entity.motionY = dropRandom.nextGaussian() * 0.05 + 0.2;
                entity.motionZ = dropRandom.nextGaussian() * 0.05;
                world.spawnEntityInWorld(entity);
            }
            workbench.setInventorySlotContents(slot, null);
        }
    }
}
