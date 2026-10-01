package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityTransientIce;

public final class BlockTransientIce extends BlockContainer {

    private final boolean wet;

    BlockTransientIce(boolean wet) {
        super(Material.ice);
        this.wet = wet;
        setBlockName("uraltezauber." + (wet ? "frosted_path" : "permafrost"));
        setBlockTextureName("minecraft:ice");
        setHardness(.5F);
        setResistance(.5F);
        setLightOpacity(0);
        slipperiness = .98F;
        if (!wet) setBlockBounds(0, 0, 0, 1, .0125F, 1);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityTransientIce();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return wet;
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return wet ? super.getCollisionBoundingBoxFromPool(world, x, y, z) : null;
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return wet || y > 0 && world.getBlock(x, y - 1, z)
            .isNormalCube() && world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.setBlockToAir(x, y, z);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (wet) return;
        if (entity instanceof EntityLivingBase living
            && world.getTileEntity(x, y, z) instanceof TileEntityTransientIce ice) ice.affect(living);
        if (entity.onGround) {
            entity.motionX = slip(entity.motionX);
            entity.motionZ = slip(entity.motionZ);
        }
    }

    public static double slip(double speed) {
        if (!Double.isFinite(speed)) return 0;
        // Never reverse fast-moving entities, unlike the unbounded original polynomial.
        return speed * Math.max(1, 1.12 - speed * speed);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int metadata) {
        if (wet && !world.isRemote && world.isAirBlock(x, y, z) && !world.provider.isHellWorld)
            world.setBlock(x, y, z, Blocks.water, 0, 3);
    }

    @Override
    public Item getItemDropped(int metadata, Random random, int fortune) {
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
}
