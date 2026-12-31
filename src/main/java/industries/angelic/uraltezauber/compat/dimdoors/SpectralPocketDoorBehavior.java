package industries.angelic.uraltezauber.compat.dimdoors;

import net.minecraft.block.Block;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.dimdev.dimdoors.api.DimDoorsLinks;

/**
 * Spectral Pocket Door: conjures a {@link BlockSpectralPocketDoor}, which leads whoever walks through it to their own
 * personal pocket, as a Personal Dimensional Door does.
 */
public final class SpectralPocketDoorBehavior extends SpectralDoorBehavior {

    @Override
    protected Block door() {
        return DimDoorsContent.SPECTRAL_POCKET_DOOR;
    }

    @Override
    protected String sound() {
        return "uraltezauber:spell.spectral_pocket_door";
    }

    /**
     * Anywhere but a personal pocket, where Dimensional Doors would make a Personal Door lead to Limbo. Never on a
     * rift, whose link it would take instead.
     */
    @Override
    protected Placement placement(World world, MovingObjectPosition hit) {
        if (!world.isRemote && DimDoorsLinks.isPersonalPocket(world)) return Placement.refused(PERSONAL_POCKET);
        if (DimDoorsLinks.isRift(world, hit.blockX, hit.blockY, hit.blockZ))
            return Placement.refused("message.uraltezauber.cast.occupied");
        return standing(world, hit);
    }
}
