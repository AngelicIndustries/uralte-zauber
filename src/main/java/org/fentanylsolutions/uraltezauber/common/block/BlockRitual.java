package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.item.ItemSpectralDust;
import org.fentanylsolutions.uraltezauber.common.protection.BlockInteractions;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityImbuementAltar;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityReceptacle;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityRitualItem;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockRitual extends BlockContainer {

    private final boolean altar;
    private IIcon top, bottom;
    private IIcon topOverlay, sideOverlay;

    BlockRitual(boolean altar) {
        super(Material.rock);
        this.altar = altar;
        setBlockName("uraltezauber." + (altar ? "imbuement_altar" : "receptacle"));
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(altar ? 5 : .5F);
        setResistance(altar ? 10 : 2);
        setStepSound(soundTypeStone);
        if (altar) setBlockBounds(0, 0, 0, 1, .75F, 1);
        else setBlockBounds(.24F, 0, .24F, .76F, .625F, .76F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return altar ? new TileEntityImbuementAltar() : new TileEntityReceptacle();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!(world.getTileEntity(x, y, z) instanceof TileEntityRitualItem tile)) return false;
        ItemStack held = player.getCurrentEquippedItem();
        // Let ItemBlock place a cup against this block instead of inserting it into the ritual.
        if (held != null && held.getItem() == Item.getItemFromBlock(ModBlocks.RECEPTACLE)) return false;
        if (world.isRemote) return true;
        if (player.isDead || player.getDistanceSq(x + .5, y + .5, z + .5) > 64
            || !BlockInteractions.canInteract(player, world, x, y, z)) return false;
        if (tile instanceof TileEntityImbuementAltar table && held != null && held.getItem() instanceof WandItem) {
            table.startRitual(player.getUniqueID());
            // Consume even an invalid/repeated activation, without casting or extracting the altar item.
            return true;
        }
        ItemStack stored = tile.getStack();
        if (stored == null && (held == null || (!altar && ItemSpectralDust.elementOf(held) == null))) return false;
        if (stored != null) {
            tile.setStack(null); // Clear first, then give/drop; never hand out the live stored stack.
            if (!player.inventory.addItemStackToInventory(stored)) player.dropPlayerItemWithRandomChoice(stored, false);
        } else {
            ItemStack inserted = held.copy();
            inserted.stackSize = 1;
            if (!player.capabilities.isCreativeMode) {
                held.stackSize--;
                if (held.stackSize == 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
            tile.setStack(inserted);
            if (!altar) world.playSoundEffect(x + .5, y + .5, z + .5, "fire.ignite", .65F, 1.25F);
        }
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block old, int metadata) {
        if (!world.isRemote && world.getTileEntity(x, y, z) instanceof TileEntityRitualItem tile) {
            ItemStack stored = tile.getStack();
            tile.setStack(null);
            if (stored != null) world.spawnEntityInWorld(new EntityItem(world, x + .5, y + .5, z + .5, stored));
        }
        super.breakBlock(world, x, y, z, old, metadata);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (world.isRemote) return;
        if (!altar && !hasSupport(world, x, y, z, world.getBlockMetadata(x, y, z))) {
            dropBlockAsItem(world, x, y, z, 0, 0);
            world.setBlockToAir(x, y, z);
        } else if (world.getTileEntity(x, y, z) instanceof TileEntityImbuementAltar table) table.checkRecipe();
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        if (!super.canPlaceBlockAt(world, x, y, z)) return false;
        if (altar) return true;
        for (int face = 1; face <= 5; face++) if (hasSupport(world, x, y, z, face)) return true;
        return false;
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, int x, int y, int z, int side) {
        return altar ? super.canPlaceBlockOnSide(world, x, y, z, side)
            : super.canPlaceBlockAt(world, x, y, z) && side >= 1 && side <= 5 && hasSupport(world, x, y, z, side);
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ,
        int metadata) {
        // Preserve metadata 0 for existing standing cups. Horizontal metadata is the outward face.
        return !altar && side >= 2 && side <= 5 ? side : 0;
    }

    private static boolean hasSupport(World world, int x, int y, int z, int metadata) {
        ForgeDirection face = metadata >= 2 && metadata <= 5 ? ForgeDirection.getOrientation(metadata)
            : ForgeDirection.UP;
        int sx = x - face.offsetX, sy = y - face.offsetY, sz = z - face.offsetZ;
        // The altar's 3/4-height sides support the bracket, although they aren't full solid faces.
        return (face != ForgeDirection.UP && world.getBlock(sx, sy, sz) == ModBlocks.IMBUEMENT_ALTAR)
            || world.isSideSolid(sx, sy, sz, face);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        setBlockBoundsForItemRender();
        if (altar) return;
        switch (world.getBlockMetadata(x, y, z)) {
            case 2 -> setBlockBounds(.24F, .125F, .42F, .76F, .6875F, 1);
            case 3 -> setBlockBounds(.24F, .125F, 0, .76F, .6875F, .58F);
            case 4 -> setBlockBounds(.42F, .125F, .24F, 1, .6875F, .76F);
            case 5 -> setBlockBounds(0, .125F, .24F, .58F, .6875F, .76F);
            default -> {}
        }
    }

    @Override
    public void setBlockBoundsForItemRender() {
        if (altar) setBlockBounds(0, 0, 0, 1, .75F, 1);
        else setBlockBounds(.24F, 0, .24F, .76F, .625F, .76F);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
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
        return altar ? 0 : -1;
    }

    @Override
    public int getLightValue(IBlockAccess world, int x, int y, int z) {
        return world.getTileEntity(x, y, z) instanceof TileEntityReceptacle tile && tile.getElement() != null ? 12 : 0;
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) {
        return world.getTileEntity(x, y, z) instanceof TileEntityRitualItem tile && tile.getStack() != null ? 15 : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (!altar && world.getTileEntity(x, y, z) instanceof TileEntityReceptacle tile && tile.getElement() != null) {
            UralteZauber.proxy
                .spawnReceptacleParticles(world, tile.flameX(), tile.flameY(), tile.flameZ(), tile.getElement());
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        blockIcon = register.registerIcon("uraltezauber:" + (altar ? "imbuement_altar_side" : "receptacle"));
        top = altar ? register.registerIcon("uraltezauber:imbuement_altar_top") : blockIcon;
        bottom = altar ? register.registerIcon("uraltezauber:imbuement_altar_bottom") : blockIcon;
        if (altar) {
            topOverlay = register.registerIcon("uraltezauber:imbuement_altar_top_overlay");
            sideOverlay = register.registerIcon("uraltezauber:imbuement_altar_side_overlay");
        }
    }

    @SideOnly(Side.CLIENT)
    public IIcon activeOverlay(boolean topFace) {
        return topFace ? topOverlay : sideOverlay;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return side == 1 ? top : side == 0 ? bottom : blockIcon;
    }
}
