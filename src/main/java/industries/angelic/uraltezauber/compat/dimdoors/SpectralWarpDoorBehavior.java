package industries.angelic.uraltezauber.compat.dimdoors;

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
        if (DimDoorsLinks.isRift(world, x, y, z) && (world.isRemote || DimDoorsLinks.hasLink(world, x, y, z)))
            return !world.isRemote && DimDoorsLinks.isClosing(world, x, y, z)
                ? Placement.refused("message.uraltezauber.cast.rift_closing")
                : Placement.at(y - 1, true);
        // A Warp Door leads out of a pocket, and nothing tunnels out of a personal one
        if (!world.isRemote && DimDoorsLinks.isPersonalPocket(world)) return Placement.refused(PERSONAL_POCKET);
        if (!world.isRemote && !DimDoorsLinks.isPocket(world))
            return Placement.refused("message.uraltezauber.cast.no_way_out");
        return standing(world, hit);
    }
}
