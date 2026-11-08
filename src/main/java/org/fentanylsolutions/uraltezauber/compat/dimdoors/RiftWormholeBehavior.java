package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.dimdev.dimdoors.api.DimDoorsLinks;
import org.dimdev.dimdoors.util.Point4D;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.player.WormholeMark;
import org.fentanylsolutions.uraltezauber.common.spell.behavior.RaySpellBehavior;

/**
 * Rift Wormhole: works as the Rift Signature does. The first cast marks the spot above the block pointed at; the
 * second, anywhere else, opens a pair of rifts linked both ways between the two. Sneak-casting forgets the mark.
 * Neither
 * end may be in Limbo or a personal pocket.
 */
public final class RiftWormholeBehavior extends RaySpellBehavior {

    @Override
    protected boolean blocksOnly() {
        return true;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        WormholeMark mark = data.getWormholeMark();
        if (player.isSneaking()) {
            if (mark != null) {
                data.setWormholeMark(null);
                RiftSpellBehavior.tell(player, "spell.uraltezauber.rift_wormhole.cleared");
            }
            return false;
        }
        World world = context.getWorld();
        if (DimDoorsLinks.isLimbo(world) || DimDoorsLinks.isPersonalPocket(world)) {
            RiftSpellBehavior.tell(player, "spell.uraltezauber.rift_wormhole.forbidden");
            return false;
        }
        int x = hit.blockX, z = hit.blockZ;
        int y = DimDoorsLinks.riftHeight(world, x, hit.blockY, z);
        if (y < 0 || y >= world.getHeight()
            || !world.blockExists(x, y, z)
            || world.getTileEntity(x, y, z) != null
            || !world.getBlock(x, y, z)
                .isReplaceable(world, x, y, z)
            || DimDoorsLinks.hasLink(world, x, y, z)
            || !RiftSpellBehavior.mayEdit(context, player, world, x, y, z, hit.sideHit)) {
            RiftSpellBehavior.tell(player, "spell.uraltezauber.rift_wormhole.blocked");
            return false;
        }
        int dimension = world.provider.dimensionId;
        int orientation = MathHelper.floor_double((player.rotationYaw + 180F) * 4F / 360F - 0.5D) & 3;
        if (mark == null) {
            data.setWormholeMark(new WormholeMark(dimension, x, y, z, orientation));
            world.playSoundEffect(x + .5, y + .5, z + .5, "dimdoors:riftStart", .6F, 1);
            RiftSpellBehavior.tell(player, "spell.uraltezauber.rift_wormhole.marked");
            return true;
        }
        if (!DimDoorsLinks.openRiftPair(
            new Point4D(mark.x(), mark.y(), mark.z(), mark.dimension()),
            mark.orientation(),
            new Point4D(x, y, z, dimension),
            orientation)) {
            RiftSpellBehavior.tell(player, "spell.uraltezauber.rift_wormhole.blocked");
            return false;
        }
        data.setWormholeMark(null);
        world.playSoundEffect(x + .5, y + .5, z + .5, "dimdoors:riftEnd", .6F, 1);
        RiftSpellBehavior.tell(player, "spell.uraltezauber.rift_wormhole.opened");
        return true;
    }
}
