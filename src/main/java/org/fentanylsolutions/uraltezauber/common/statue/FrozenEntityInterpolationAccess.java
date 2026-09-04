package org.fentanylsolutions.uraltezauber.common.statue;

/** Mixin bridge to vanilla's pending client position/rotation interpolation. */
public interface FrozenEntityInterpolationAccess {

    int uraltezauber$getPendingInterpolationSteps();

    double uraltezauber$getPendingX();

    double uraltezauber$getPendingY();

    double uraltezauber$getPendingZ();

    double uraltezauber$getPendingYaw();

    double uraltezauber$getPendingPitch();

    void uraltezauber$clearPendingInterpolation(double x, double y, double z, float yaw, float pitch);
}
