package industries.angelic.uraltezauber.common.statue;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

import industries.angelic.uraltezauber.common.effect.MaterialBuoyancy;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;

/** Shared statue physics: ordinary gravity in air, buoyancy in water, and collision-aware landing damage. */
public final class StatueBuoyancy {

    /** Moves the statue for this tick; whoever stands on it is carried by {@code carries}, once every box is locked. */
    static void tick(EntityLivingBase entity, NBTTagCompound state, java.util.List<Runnable> carries) {
        if (entity.worldObj.isRemote || state.getInteger("anchorParts") > 0) return;
        StatuePose before = StatuePose.readFrom(state);
        before.applyTo(entity);
        double surface = MaterialBuoyancy.waterline(entity);
        boolean inWater = Double.isFinite(surface);
        double dy;
        if (inWater) {
            state.setFloat("statueFallDistance", 0);
            if (FrozenEntityState.isPetrified(entity)) {
                dy = -.055;
            } else {
                double bob = surfaceBob(entity.worldObj.getTotalWorldTime(), entity.getEntityId());
                double error = surface + bob - (entity.boundingBox.minY + entity.height * .72);
                dy = state.getDouble("floatVelocity") * .65 + MaterialBuoyancy.floatingVelocity(error) * .35;
            }
        } else {
            dy = gravityVelocity(state.getDouble("floatVelocity"));
        }
        boolean wasMoving = state.getDouble("driftPreviousY") != before.y() && state.hasKey("driftPreviousY");
        state.setDouble("driftPreviousY", before.y());
        if (dy != 0) {
            java.util.List<net.minecraft.entity.Entity> riders = StatueRiders.standingOn(entity);
            boolean noClip = entity.noClip;
            try {
                entity.noClip = false;
                entity.moveEntity(0, dy, 0);
            } finally {
                entity.noClip = noClip;
            }
            StatuePose after = new StatuePose(
                before.x(),
                entity.posY,
                before.z(),
                before.yaw(),
                before.pitch(),
                before.headYaw(),
                before.bodyYaw());
            state.setDouble("floatVelocity", after.y() - before.y());
            if (Math.abs(after.y() - before.y()) > 1e-7) {
                after.writeTo(state);
                MultipartEntitySupport.translateCapturedParts(entity, after.y() - before.y());
            }
            double moved = after.y() - before.y();
            carries.add(() -> StatueRiders.carry(entity, riders, moved));
        } else {
            state.setDouble("floatVelocity", 0);
        }
        if (Math.abs(
            StatuePose.readFrom(state)
                .y() - before.y())
            > 1e-7 || wasMoving) UralteZauberNetwork.syncFrozenEntity(entity);
        entity.fallDistance = 0; // Held poses reset vanilla's accumulator; retain it in the shared persistent state.
        if (!inWater) {
            // Entering water cushions a fall even if a fast step crosses the waterline this tick.
            if (Double.isFinite(MaterialBuoyancy.waterline(entity))) {
                state.setFloat("statueFallDistance", 0);
            } else {
                float distance = state.getFloat("statueFallDistance") + (float) Math.max(0, before.y() - entity.posY);
                state.setFloat("statueFallDistance", entity.onGround ? 0 : distance);
                if (entity.onGround) StatueFall.land(entity, distance);
            }
        }
    }

    static double gravityVelocity(double previous) {
        // Vanilla living-entity gravity and vertical drag, not the former slow water-drain settle.
        return (previous - .08) * .98;
    }

    /** Slow, distinct bobbing for each statue; the movement controller smooths the 24 cm peak-to-peak target. */
    public static double surfaceBob(long tick, int entityId) {
        return Math.sin(tick * Math.PI / 55 + entityId * 1.7) * .12;
    }

    private StatueBuoyancy() {}
}
