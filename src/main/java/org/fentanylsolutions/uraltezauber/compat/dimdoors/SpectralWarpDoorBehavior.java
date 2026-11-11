package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import net.minecraft.block.Block;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.dimdev.dimdoors.api.DimDoorsLinks;

/**
 * Spectral Warp Door: conjures a {@link BlockSpectralWarpDoor}. As with a Warp Door placed by hand, it leads out of a
 * pocket dimension, or uses the link of a rift it is set on.
 */
public final class SpectralWarpDoorBehavior extends SpectralDoorBehavior {

    @Override
    protected Block door() {
        return DimDoorsContent.SPECTRAL_WARP_DOOR;
    }

    @Override
    protected String sound() {
        return "uraltezauber:spell.spectral_warp_door";
    }

    @Override
    protected Placement placement(World world, MovingObjectPosition hit) {
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        // The door's upper half takes the rift's place, unless the rift is closing, as a door placed by hand
        if (DimDoorsLinks.isRift(world, x, y, z) && DimDoorsLinks.hasLink(world, x, y, z))
            return DimDoorsLinks.isClosing(world, x, y, z) ? null : new Placement(y - 1, true);
        // A Warp Door leads out of a pocket, and nothing tunnels out of a personal one
        if (!DimDoorsLinks.isPocket(world) || DimDoorsLinks.isPersonalPocket(world)) return null;
        return standing(world, hit);
    }
}
