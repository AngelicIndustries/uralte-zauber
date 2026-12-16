package industries.angelic.uraltezauber.common.statue;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;

/**
 * Carries whoever stands on a statue as it floats up or settles down. A box that rises into an entity can't lift it in
 * 1.7.10, since movement ignores boxes it already overlaps: a player on a bobbing statue sank into it and fell through.
 * Each side moves only what it decides the position of: the server its mobs and items, a client its own player. A
 * multipart statue is stood on through its parts' boxes as much as its own.
 */
public final class StatueRiders {

    /** How far below or above a statue box's top an entity's feet may be and still count as standing on it. */
    private static final double STANDING_TOLERANCE = 0.1;

    /** The entities resting on one of {@code statue}'s boxes, measured before it moves. */
    public static List<Entity> standingOn(EntityLivingBase statue) {
        List<Entity> riders = new ArrayList<>();
        if (statue == null || statue.worldObj == null) return riders;
        List<AxisAlignedBB> surfaces = surfaces(statue);
        AxisAlignedBB reach = null;
        for (AxisAlignedBB box : surfaces) {
            AxisAlignedBB top = AxisAlignedBB.getBoundingBox(
                box.minX,
                box.maxY - STANDING_TOLERANCE,
                box.minZ,
                box.maxX,
                box.maxY + STANDING_TOLERANCE,
                box.maxZ);
            reach = reach == null ? top : reach.func_111270_a(top);
        }
        for (Object candidate : statue.worldObj.getEntitiesWithinAABBExcludingEntity(statue, reach)) {
            Entity entity = (Entity) candidate;
            if (!movesHere(entity) || entity.ridingEntity != null
                || MultipartEntitySupport.resolveLivingOwner(entity) == statue
                || FrozenEntityState.solidCollisionBox(entity) != null) continue;
            if (!Double.isNaN(topUnder(entity.boundingBox, surfaces))) riders.add(entity);
        }
        return riders;
    }

    /**
     * Moves the riders found before {@code statue} and its parts moved by the distance they actually moved, and sets
     * their feet exactly on the top they now stand on. Movement treats a box whose top is even a rounding error above
     * an entity's feet as one it is inside, and lets it fall through.
     */
    public static void carry(EntityLivingBase statue, List<Entity> riders, double dy) {
        if (dy == 0 || riders.isEmpty()) return;
        List<AxisAlignedBB> surfaces = surfaces(statue);
        for (Entity rider : riders) {
            // Rising, the statue now overlaps the rider's feet, and movement ignores a box it overlaps
            rider.moveEntity(0, dy, 0);
            AxisAlignedBB box = rider.boundingBox;
            double top = topUnder(box, surfaces);
            if (Double.isNaN(top)) continue;
            box.setBounds(box.minX, top, box.minZ, box.maxX, top + (box.maxY - box.minY), box.maxZ);
            rider.posY = top + rider.yOffset - rider.ySize;
            rider.onGround = true;
            if (dy > 0) rider.fallDistance = 0;
        }
    }

    /** The statue's own box and those of its frozen parts. */
    static List<AxisAlignedBB> surfaces(EntityLivingBase statue) {
        List<AxisAlignedBB> surfaces = new ArrayList<>();
        surfaces.add(statue.boundingBox);
        for (Entity part : MultipartEntitySupport.ownedParts(statue)) {
            if (MultipartEntitySupport.isCapturedFrozenPart(part)) surfaces.add(part.boundingBox);
        }
        return surfaces;
    }

    /**
     * The highest top among {@code surfaces} that {@code feet} rests on: under its footprint, within the tolerance of
     * its bottom. NaN when it rests on none.
     */
    static double topUnder(AxisAlignedBB feet, List<AxisAlignedBB> surfaces) {
        double best = Double.NaN;
        for (AxisAlignedBB surface : surfaces) {
            if (feet.maxX <= surface.minX || feet.minX >= surface.maxX
                || feet.maxZ <= surface.minZ
                || feet.minZ >= surface.maxZ) continue;
            if (Math.abs(feet.minY - surface.maxY) > STANDING_TOLERANCE) continue;
            if (Double.isNaN(best) || surface.maxY > best) best = surface.maxY;
        }
        return best;
    }

    /** Whether this side decides where {@code entity} is: the server for all but players, a client for its own. */
    static boolean movesHere(Entity entity) {
        if (!entity.worldObj.isRemote) return !(entity instanceof EntityPlayer);
        // Only the client's own player is a client world entity on a client
        return entity instanceof EntityLivingBase living && living.isClientWorld();
    }

    private StatueRiders() {}
}
