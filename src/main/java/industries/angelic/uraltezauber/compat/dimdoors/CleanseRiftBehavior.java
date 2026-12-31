package industries.angelic.uraltezauber.compat.dimdoors;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

import org.dimdev.dimdoors.DimDoors;
import org.dimdev.dimdoors.api.DimDoorsLinks;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.config.GameplayConfig;

/**
 * Cleanse Rift: closes the rift pointed at as the Rift Remover does. It shrinks away and its link is deleted. Rifts
 * within 6 blocks close with it only if {@link GameplayConfig#cleanseRiftClosesNearby}.
 */
public final class CleanseRiftBehavior extends RiftSpellBehavior {

    @Override
    protected String refuseRift(World world, int x, int y, int z) {
        return DimDoorsLinks.isClosing(world, x, y, z) ? "spell.uraltezauber.cleanse_rift.already_closing" : null;
    }

    @Override
    protected boolean onRift(SpellCastContext context, EntityPlayer player, World world, int x, int y, int z,
        MovingObjectPosition hit) {
        if (DimDoorsLinks.isClosing(world, x, y, z)) {
            tell(player, "spell.uraltezauber.cleanse_rift.already_closing");
            return false;
        }
        if (MinecraftForge.EVENT_BUS.post(
            new BlockEvent.BreakEvent(x, y, z, world, DimDoors.blockRift, world.getBlockMetadata(x, y, z), player))
            || !DimDoorsLinks.closeRift(world, x, y, z, GameplayConfig.cleanseRiftClosesNearby)) return false;
        // The closing rift makes its own sound
        return true;
    }
}
