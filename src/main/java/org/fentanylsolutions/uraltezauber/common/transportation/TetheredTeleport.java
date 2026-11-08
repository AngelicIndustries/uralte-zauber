package org.fentanylsolutions.uraltezauber.common.transportation;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;

/**
 * Spectral Tether: a rider who teleports takes their animal or vehicle along. Without the charm, or where the mount
 * and its rider don't both fit, the player teleports alone and leaves the mount behind, as before.
 */
public final class TetheredTeleport {

    private static final String ET_FUTURUM_BOAT = "ganymedes01.etfuturum.entities.EntityNewBoat";

    /** The mount that would come along on a teleport, or null. */
    public static Entity mount(EntityPlayer player) {
        return player.ridingEntity != null && ArtefactAccess.isActive(player, ModItems.CHARM_MOUNT_TELEPORTING)
            ? player.ridingEntity
            : null;
    }

    /** Whether a teleport ray should stop at water, so that a boat that comes along lands on the surface. */
    public static boolean landsOnWater(Entity mount) {
        return mount instanceof EntityBoat || mount != null && mount.getClass()
            .getName()
            .startsWith(ET_FUTURUM_BOAT);
    }

    /**
     * Where the mount can stand near the target with its rider's head still clear of blocks, or null if they don't
     * both fit. A seated rider's box may dip into the mount, so only the part above the mount is checked.
     */
    public static Vec3 find(EntityPlayer player, Entity mount, Vec3 target) {
        Vec3 safe = TeleportationSpace.find(mount, target);
        if (safe == null) return null;
        double riderY = safe.yCoord + mount.getMountedYOffset() + player.getYOffset();
        double headTop = riderY - player.yOffset + player.height;
        double mountTop = safe.yCoord - mount.yOffset + mount.height;
        if (headTop <= mountTop) return safe;
        double half = player.width / 2;
        AxisAlignedBB head = AxisAlignedBB.getBoundingBox(
            safe.xCoord - half,
            mountTop,
            safe.zCoord - half,
            safe.xCoord + half,
            headTop,
            safe.zCoord + half);
        return player.worldObj.func_147461_a(head)
            .isEmpty() ? safe : null;
    }

    /** Moves the player to a spot, and the mount with them if there is one, then seats them again. */
    public static void move(EntityPlayer player, Entity mount, double x, double y, double z) {
        if (player.ridingEntity != null) player.mountEntity(null);
        if (mount != null) {
            mount.setLocationAndAngles(x, y, z, mount.rotationYaw, mount.rotationPitch);
            mount.motionX = mount.motionY = mount.motionZ = 0;
            mount.fallDistance = 0;
        }
        player.setPositionAndUpdate(x, y, z);
        if (mount != null) player.mountEntity(mount);
    }

    private TetheredTeleport() {}
}
