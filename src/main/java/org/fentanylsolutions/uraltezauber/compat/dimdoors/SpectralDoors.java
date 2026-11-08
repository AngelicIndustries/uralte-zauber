package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.IconFlipped;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.dimdev.dimdoors.api.DimDoorsLinks;
import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** What the {@link SpectralDoor}s share: their look and how they let go of their link. */
final class SpectralDoors {

    /** One half's spectral texture, and the same flipped for the side a door shows from behind. */
    @SideOnly(Side.CLIENT)
    static IIcon[] half(IIconRegister register, String half) {
        IIcon icon = register.registerIcon(UralteZauber.MODID + ":spectral_warp_door_" + half);
        return new IIcon[] { icon, new IconFlipped(icon, true, false) };
    }

    @SideOnly(Side.CLIENT)
    static IIcon clear(IIconRegister register) {
        return register.registerIcon(UralteZauber.MODID + ":clear");
    }

    /**
     * Whether a side is where the door's halves meet. Doors always draw those faces; through a translucent door they
     * show as a seam, so they get a clear texture.
     */
    static boolean isSeam(IBlockAccess world, int x, int y, int z, int side, Block door) {
        boolean upper = (world.getBlockMetadata(x, y, z) & 8) != 0;
        return side == (upper ? 0 : 1) && world.getBlock(x, upper ? y - 1 : y + 1, z) == door;
    }

    /**
     * When a door's upper half is broken, a conjured door takes its own link with it. A borrowed rift's link stays,
     * and the rift grows back.
     */
    static void releaseLink(World world, int x, int y, int z, int oldMeta) {
        if (!world.isRemote && (oldMeta & 8) != 0
            && !(world.getTileEntity(x, y, z) instanceof TileEntitySpectralDoor door && door.isBorrowed()))
            DimDoorsLinks.close(world, x, y, z);
    }

    private SpectralDoors() {}
}
