package industries.angelic.uraltezauber.compat.dimdoors;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.dimdev.dimdoors.api.DimDoorsLinks;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;

/**
 * Stabilize Rift: stabilizes the rift pointed at for good, as the Rift Stabilizer does. It stops growing, unravelling
 * blocks, spreading and spawning Endermen.
 */
public final class StabilizeRiftBehavior extends RiftSpellBehavior {

    @Override
    protected String refuseRift(World world, int x, int y, int z) {
        return DimDoorsLinks.isStabilized(world, x, y, z) ? "spell.uraltezauber.stabilize_rift.already_stable" : null;
    }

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
