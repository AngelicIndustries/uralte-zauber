package org.fentanylsolutions.uraltezauber.common.statue;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

import com.github.bsideup.jabel.Desugar;

/** Position and facing shared by every entity-backed statue implementation. */
@Desugar
public record StatuePose(double x, double y, double z, float yaw, float pitch, float headYaw, float bodyYaw) {

    private static final String X_TAG = "x";
    private static final String Y_TAG = "y";
    private static final String Z_TAG = "z";
    private static final String YAW_TAG = "yaw";
    private static final String PITCH_TAG = "pitch";
    private static final String HEAD_YAW_TAG = "headYaw";
    private static final String BODY_YAW_TAG = "bodyYaw";

    public static final StatuePose ORIGIN = new StatuePose(0, 0, 0, 0, 0, 0, 0);

    public static StatuePose capture(EntityLivingBase entity) {
        return new StatuePose(
            entity.posX,
            entity.posY,
            entity.posZ,
            entity.rotationYaw,
            entity.rotationPitch,
            entity.rotationYawHead,
            entity.renderYawOffset);
    }

    public static StatuePose readFrom(NBTTagCompound compound) {
        return new StatuePose(
            compound.getDouble(X_TAG),
            compound.getDouble(Y_TAG),
            compound.getDouble(Z_TAG),
            compound.getFloat(YAW_TAG),
            compound.getFloat(PITCH_TAG),
            compound.getFloat(HEAD_YAW_TAG),
            compound.getFloat(BODY_YAW_TAG));
    }

    public static StatuePose readFrom(NBTTagCompound parent, String key) {
        return parent != null && parent.hasKey(key, 10) ? readFrom(parent.getCompoundTag(key)) : null;
    }

    public void writeTo(NBTTagCompound compound) {
        compound.setDouble(X_TAG, x);
        compound.setDouble(Y_TAG, y);
        compound.setDouble(Z_TAG, z);
        compound.setFloat(YAW_TAG, yaw);
        compound.setFloat(PITCH_TAG, pitch);
        compound.setFloat(HEAD_YAW_TAG, headYaw);
        compound.setFloat(BODY_YAW_TAG, bodyYaw);
    }

    public void writeTo(NBTTagCompound parent, String key) {
        NBTTagCompound compound = new NBTTagCompound();
        writeTo(compound);
        parent.setTag(key, compound);
    }

    public void applyTo(EntityLivingBase entity) {
        entity.setPosition(x, y, z);
        entity.prevPosX = entity.lastTickPosX = x;
        entity.prevPosY = entity.lastTickPosY = y;
        entity.prevPosZ = entity.lastTickPosZ = z;
        applyRotationTo(entity);
        entity.motionX = 0;
        entity.motionY = 0;
        entity.motionZ = 0;
        entity.fallDistance = 0;
        entity.moveForward = 0;
        entity.moveStrafing = 0;
        clearPendingInterpolation(entity);
    }

    public void applyRotationTo(EntityLivingBase entity) {
        entity.rotationYaw = entity.prevRotationYaw = yaw;
        entity.rotationPitch = entity.prevRotationPitch = pitch;
        entity.rotationYawHead = entity.prevRotationYawHead = headYaw;
        entity.renderYawOffset = entity.prevRenderYawOffset = bodyYaw;
    }

    /** Releases a statue without replaying movement interpolation queued while its pose was held. */
    public void releaseTo(EntityLivingBase entity) {
        applyRotationTo(entity);
        entity.prevPosX = entity.lastTickPosX = entity.posX;
        entity.prevPosY = entity.lastTickPosY = entity.posY;
        entity.prevPosZ = entity.lastTickPosZ = entity.posZ;
        clearPendingInterpolation(entity);
    }

    public static void clearPendingInterpolation(EntityLivingBase entity) {
        if (!(entity instanceof FrozenEntityInterpolationAccess access)) {
            return;
        }
        FrozenEntityDiagnostics.logClearedInterpolation(entity, access);
        access.uraltezauber$clearPendingInterpolation(
            entity.posX,
            entity.posY,
            entity.posZ,
            entity.rotationYaw,
            entity.rotationPitch);
    }

    public boolean isFinite() {
        return Double.isFinite(x) && Double.isFinite(y)
            && Double.isFinite(z)
            && Float.isFinite(yaw)
            && Float.isFinite(pitch)
            && Float.isFinite(headYaw)
            && Float.isFinite(bodyYaw);
    }
}
