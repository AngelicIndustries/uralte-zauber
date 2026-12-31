package industries.angelic.uraltezauber.compat.dimdoors;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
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

import org.dimdev.dimdoors.blocks.WarpDoor;
import org.dimdev.dimdoors.config.DDProperties;
import org.dimdev.dimdoors.util.Point4D;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock;

/**
 * A Warp Door of spectral blocks, conjured by Spectral Warp Door for a while. In every other way it is a Warp Door,
 * and the far end of its safe exit is one too, standing on a spectral platform. When its time is up, its tile entity
 * takes the door and its link away, leaving no rift.
 */
public final class BlockSpectralWarpDoor extends WarpDoor implements SpectralDoor {

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public boolean shouldSideBeRendered(net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        // One a sneaking click would let go is drawn by the dispel preview instead, grey and see-through
        if (industries.angelic.uraltezauber.client.render.DispelPreview.hidesFace(x, y, z, side)) return false;
        return super.shouldSideBeRendered(world, x, y, z, side);
    }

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
        upperTextures = SpectralDoors.half(register, "upper");
        lowerTextures = SpectralDoors.half(register, "lower");
        clear = SpectralDoors.clear(register);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        return SpectralDoors.isSeam(world, x, y, z, side, this) ? clear : super.getIcon(world, x, y, z, side);
    }

    /** Translucent, like a spectral block, and drawn after the portal so the portal shows behind it. */
    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntitySpectralDoor();
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block oldBlock, int oldMeta) {
        SpectralDoors.releaseLink(world, x, y, z, oldMeta);
        super.breakBlock(world, x, y, z, oldBlock, oldMeta);
    }

    @Override
    public void placeExitDoor(World world, int x, int y, int z, int orientation, Point4D source) {
        ItemDoor.placeDoorBlock(world, x, y, z, orientation, this);
        if (world.getTileEntity(x, y + 1, z) instanceof TileEntitySpectralDoor far)
            far.pairWith(TileEntitySpectralDoor.at(source));
    }

    @Override
    public void placeExitPlatformBlock(World world, int x, int y, int z, Point4D source) {
        TileEntitySpectralDoor near = TileEntitySpectralDoor.at(source);
        // A sustained door's platform stands on the far end's lease, renewed with it
        long remaining = near == null ? 0 : near.sustained() ? TileEntitySpectralDoor.LEASE : near.remainingTicks();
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
