package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntitySnare;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockSnare extends BlockContainer {

    BlockSnare() {
        super(Material.plants);
        setBlockName("uraltezauber.snare");
        setHardness(0);
        setStepSound(Block.soundTypeGrass);
        setBlockBounds(0, 0, 0, 1, 0.0625F, 1);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntitySnare();
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (world.isRemote || !(entity instanceof EntityLivingBase living)
            || !(world.getTileEntity(x, y, z) instanceof TileEntitySnare snare)
            || !snare.isInitialized()
            || !SpellDamage.canAffect(snare.getOwner(), living)) {
            return;
        }
        if (!SpellDamage.isImmune(SpellDamageType.MAGIC, living)) {
            SpellDamage
                .attackDirect(SpellIds.SNARE, snare.getOwner(), living, snare.getDamage(), SpellDamageType.MAGIC);
        }
        living.addPotionEffect(
            new PotionEffect(Potion.moveSlowdown.id, snare.getEffectDuration(), snare.getEffectStrength()));
        world.setBlockToAir(x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        super.onNeighborBlockChange(world, x, y, z, neighbor);
        if (!world.isSideSolid(x, y - 1, z, ForgeDirection.UP)) {
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 23;
    }

    @Override
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return 0xFFFFFF;
    }

    @Override
    public int getRenderColor(int metadata) {
        return 0xFFFFFF;
    }

    @Override
    public int getBlockColor() {
        return 0xFFFFFF;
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
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        blockIcon = register.registerIcon("uraltezauber:snare");
    }
}
