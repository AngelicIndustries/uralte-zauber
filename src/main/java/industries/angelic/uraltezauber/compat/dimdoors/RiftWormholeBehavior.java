package industries.angelic.uraltezauber.compat.dimdoors;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.dimdev.dimdoors.api.DimDoorsLinks;
import org.dimdev.dimdoors.util.Point4D;

import industries.angelic.uraltezauber.api.spell.casting.SneakCastUndoes;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.player.WormholeMark;
import industries.angelic.uraltezauber.common.spell.behavior.RaySpellBehavior;

/**
 * Rift Wormhole: works as the Rift Signature does. The first cast marks the spot above the block pointed at; the
 * second, anywhere else, opens a pair of rifts linked both ways between the two. Sneak-casting forgets the mark.
 * Neither
 * end may be in Limbo or a personal pocket.
 */
public final class RiftWormholeBehavior extends RaySpellBehavior implements SneakCastUndoes {

    @Override
    protected boolean blocksOnly() {
        return true;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    public boolean undo(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        if (!data.setWormholeMark(null)) return false;
        RiftSpellBehavior.tell(player, "spell.uraltezauber.rift_wormhole.cleared");
        return true;
    }

    @Override
    public boolean castsWhenNothingIsUndone() {
        return false;
    }

    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        World world = context.getWorld();
        // Only the server has the link registry and the pocket's ownership.
        if (world.isRemote) return null;
        if (!(context.getCaster() instanceof EntityPlayer player) || DimDoorsLinks.isLimbo(world)
            || DimDoorsLinks.isPersonalPocket(world)) return "spell.uraltezauber.rift_wormhole.forbidden";
        int x = hit.blockX, z = hit.blockZ;
        int y = DimDoorsLinks.riftHeight(world, x, hit.blockY, z);
        if (y < 0 || y >= world.getHeight()
            || !world.blockExists(x, y, z)
            || world.getTileEntity(x, y, z) != null
            || !world.getBlock(x, y, z)
                .isReplaceable(world, x, y, z)
            || DimDoorsLinks.hasLink(world, x, y, z)
            || !RiftSpellBehavior.mayEdit(context, player, world, x, y, z, hit.sideHit)) {
            return "spell.uraltezauber.rift_wormhole.blocked";
        }
        return null;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        if (player.isSneaking()) {
            undo(context);
            return false;
        }
        String refusal = refuseBlock(context, trace, hit);
        if (refusal != null) {
            RiftSpellBehavior.tell(player, refusal);
            return false;
        }
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        WormholeMark mark = data.getWormholeMark();
        World world = context.getWorld();
        int x = hit.blockX, z = hit.blockZ;
        int y = DimDoorsLinks.riftHeight(world, x, hit.blockY, z);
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
