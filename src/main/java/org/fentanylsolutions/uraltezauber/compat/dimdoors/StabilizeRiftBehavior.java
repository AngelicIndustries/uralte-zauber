package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.dimdev.dimdoors.api.DimDoorsLinks;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;

/**
 * Stabilize Rift: stabilizes the rift pointed at for good, as the Rift Stabilizer does. It stops growing, unravelling
 * blocks, spreading and spawning Endermen.
 */
public final class StabilizeRiftBehavior extends RiftSpellBehavior {

    @Override
    protected boolean onRift(SpellCastContext context, EntityPlayer player, World world, int x, int y, int z,
        MovingObjectPosition hit) {
        if (DimDoorsLinks.isStabilized(world, x, y, z)) {
            tell(player, "spell.uraltezauber.stabilize_rift.already_stable");
            return false;
        }
        if (!DimDoorsLinks.stabilizeRift(world, x, y, z)) return false;
        world.playSoundEffect(x + .5, y + .5, z + .5, "dimdoors:riftClose", .6F, 1.5F);
        tell(player, "spell.uraltezauber.stabilize_rift.stabilized");
        return true;
    }
}
