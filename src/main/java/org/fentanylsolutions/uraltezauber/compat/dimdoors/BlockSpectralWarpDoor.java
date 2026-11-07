package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.IconFlipped;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.dimdev.dimdoors.api.DimDoorsLinks;
import org.dimdev.dimdoors.blocks.WarpDoor;
import org.dimdev.dimdoors.config.DDProperties;
import org.dimdev.dimdoors.util.Point4D;
import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityExpiringSpellBlock;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A Warp Door of spectral blocks, conjured by Spectral Warp Door for a while. In every other way it is a Warp Door,
 * and the far end of its safe exit is one too, standing on a spectral platform. When its time is up, its tile entity
 * takes the door and its link away, leaving no rift.
 */
public final class BlockSpectralWarpDoor extends WarpDoor {

    @SideOnly(Side.CLIENT)
    private IIcon clear;

    public BlockSpectralWarpDoor() {
        super(Material.glass, DDProperties.instance());
        setHardness(-1F);
        setResistance(6000000F);
        setLightLevel(0.5F);
        setStepSound(soundTypeGlass);
        setBlockName(UralteZauber.MODID + ".spectral_warp_door");
    }

    @Override
    public Item getDoorItem() {
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        upperTextures = new IIcon[2];
        lowerTextures = new IIcon[2];
        upperTextures[0] = register.registerIcon(UralteZauber.MODID + ":spectral_warp_door_upper");
        lowerTextures[0] = register.registerIcon(UralteZauber.MODID + ":spectral_warp_door_lower");
        upperTextures[1] = new IconFlipped(upperTextures[0], true, false);
        lowerTextures[1] = new IconFlipped(lowerTextures[0], true, false);
        clear = register.registerIcon(UralteZauber.MODID + ":clear");
    }

    /**
     * Doors always draw the faces where their halves meet. Through a translucent door those show as a seam, so they
     * get a clear texture.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        boolean upper = (world.getBlockMetadata(x, y, z) & 8) != 0;
        if (side == (upper ? 0 : 1) && world.getBlock(x, upper ? y - 1 : y + 1, z) == this) return clear;
        return super.getIcon(world, x, y, z, side);
    }

    /** Translucent, like a spectral block, and drawn after the portal so the portal shows behind it. */
    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntitySpectralWarpDoor();
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block oldBlock, int oldMeta) {
        // A conjured door takes its own link with it; a borrowed rift's link stays, and the rift grows back
        if (!world.isRemote && (oldMeta & 8) != 0
            && !(world.getTileEntity(x, y, z) instanceof TileEntitySpectralWarpDoor door && door.isBorrowed()))
            DimDoorsLinks.close(world, x, y, z);
        super.breakBlock(world, x, y, z, oldBlock, oldMeta);
    }

    @Override
    public void placeExitDoor(World world, int x, int y, int z, int orientation, Point4D source) {
        ItemDoor.placeDoorBlock(world, x, y, z, orientation, this);
        if (world.getTileEntity(x, y + 1, z) instanceof TileEntitySpectralWarpDoor far)
            far.pairWith(TileEntitySpectralWarpDoor.at(source));
    }

    @Override
    public void placeExitPlatformBlock(World world, int x, int y, int z, Point4D source) {
        TileEntitySpectralWarpDoor near = TileEntitySpectralWarpDoor.at(source);
        long remaining = near == null ? 0 : near.remainingTicks();
        if (remaining <= 0) {
            super.placeExitPlatformBlock(world, x, y, z, source);
            return;
        }
        // The platform fades with the doors
        world.setBlock(x, y, z, ModBlocks.SPECTRAL_BLOCK, 0, 2);
        if (world.getTileEntity(x, y, z) instanceof TileEntityExpiringSpellBlock block)
            block.initialize((int) Math.min(Integer.MAX_VALUE, remaining));
    }
}
