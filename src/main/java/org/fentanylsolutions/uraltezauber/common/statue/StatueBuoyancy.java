package org.fentanylsolutions.uraltezauber.common.statue;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.common.effect.MaterialBuoyancy;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;

/** Frozen animation, not frozen physics: ice bobs at its waterline and stone settles on the bottom. */
public final class StatueBuoyancy {

    static void tick(EntityLivingBase entity, NBTTagCompound state) {
        if (entity.worldObj.isRemote || state.getInteger("anchorParts") > 0) return;
        StatuePose before = StatuePose.readFrom(state);
        double surface = MaterialBuoyancy.waterline(entity);
        double dy = 0;
        if (Double.isFinite(surface)) {
            if (FrozenEntityState.isPetrified(entity)) {
                dy = -.055;
            } else {
                double bob = surfaceBob(entity.worldObj.getTotalWorldTime(), entity.getEntityId());
                double error = surface + bob - (entity.boundingBox.minY + entity.height * .72);
                dy = state.getDouble("floatVelocity") * .65 + MaterialBuoyancy.floatingVelocity(error) * .35;
            }
        } else if (state.getBoolean("waterborne")) {
            // If water drains away, a formerly floating statue should settle back onto solid ground.
            dy = Math.max(-.3, state.getDouble("floatVelocity") - .04);
        }
        if (Double.isFinite(surface)) state.setBoolean("waterborne", true);
        boolean wasMoving = state.getDouble("driftPreviousY") != before.y() && state.hasKey("driftPreviousY");
        state.setDouble("driftPreviousY", before.y());
        if (dy != 0) {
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
        } else {
            state.setDouble("floatVelocity", 0);
        }
        if (Math.abs(
            StatuePose.readFrom(state)
                .y() - before.y())
            > 1e-7 || wasMoving) UralteZauberNetwork.syncFrozenEntity(entity);
    }

    /** Slow, distinct bobbing for each statue; the movement controller smooths the 24 cm peak-to-peak target. */
    public static double surfaceBob(long tick, int entityId) {
        return Math.sin(tick * Math.PI / 55 + entityId * 1.7) * .12;
    }

    private StatueBuoyancy() {}
}
