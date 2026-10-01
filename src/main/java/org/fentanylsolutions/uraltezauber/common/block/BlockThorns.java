package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityThorns;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Two-block plant, with eight growth stages encoded directly in 1.7 metadata. */
public final class BlockThorns extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    BlockThorns() {
        super(Material.plants);
        setBlockName("uraltezauber.thorns");
        setHardness(4);
        setStepSound(soundTypeGrass);
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return (meta & 8) == 0;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return (meta & 8) == 0 ? new TileEntityThorns() : null;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 1;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        if ((world.getBlockMetadata(x, y, z) & 8) != 0)
            return world.getBlock(x, y - 1, z) == this && (world.getBlockMetadata(x, y - 1, z) & 8) == 0;
        return world.getBlock(x, y - 1, z)
            .isNormalCube() && World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)
            && world.getBlock(x, y + 1, z) == this
            && (world.getBlockMetadata(x, y + 1, z) & 8) != 0;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.setBlockToAir(x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block old, int meta) {
        super.breakBlock(world, x, y, z, old, meta);
        int otherY = y + ((meta & 8) == 0 ? 1 : -1);
        if (!world.isRemote && world.blockExists(x, otherY, z)
            && world.getBlock(x, otherY, z) == this
            && (world.getBlockMetadata(x, otherY, z) & 8) != (meta & 8)) world.setBlockToAir(x, otherY, z);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity target) {
        if (target instanceof EntityLivingBase living) {
            int baseY = y - ((world.getBlockMetadata(x, y, z) & 8) == 0 ? 0 : 1);
            if (world.getTileEntity(x, baseY, z) instanceof TileEntityThorns thorns && thorns.affect(living))
                target.setInWeb();
        }
    }

    @Override
    public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player) {
        onEntityCollidedWithBlock(world, x, y, z, player);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return false;
    }

    @Override
    public int getMobilityFlag() {
        return 2;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[16];
        for (int i = 0; i < 16; i++)
            icons[i] = register.registerIcon("uraltezauber:thorns_" + (i < 8 ? "lower_" : "upper_") + (i & 7));
        blockIcon = icons[7];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[meta & 15];
    }
}
