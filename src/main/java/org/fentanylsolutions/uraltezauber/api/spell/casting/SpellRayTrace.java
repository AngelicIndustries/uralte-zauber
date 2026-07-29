package org.fentanylsolutions.uraltezauber.api.spell.casting;

import java.util.Objects;

import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/**
 * Immutable result of one server-authoritative spell ray.
 */
public final class SpellRayTrace {

    private final Vec3 origin;
    private final Vec3 direction;
    private final MovingObjectPosition hit;
    private final double distance;

    public SpellRayTrace(Vec3 origin, Vec3 direction, MovingObjectPosition hit, double distance) {
        this.origin = copy(Objects.requireNonNull(origin, "origin"));
        this.direction = copy(Objects.requireNonNull(direction, "direction"));
        this.hit = hit;
        if (!Double.isFinite(distance) || distance < 0) {
            throw new IllegalArgumentException("Ray distance must be a non-negative finite number");
        }
        double directionLengthSquared = direction.xCoord * direction.xCoord + direction.yCoord * direction.yCoord
            + direction.zCoord * direction.zCoord;
        if (!Double.isFinite(directionLengthSquared) || Math.abs(directionLengthSquared - 1) > 0.0001) {
            throw new IllegalArgumentException("Ray direction must be normalized");
        }
        this.distance = distance;
    }

    public Vec3 getOrigin() {
        return copy(origin);
    }

    public Vec3 getDirection() {
        return copy(direction);
    }

    public MovingObjectPosition getHit() {
        return hit;
    }

    public double getDistance() {
        return distance;
    }

    public Vec3 getEnd() {
        return origin.addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
    }

    private static Vec3 copy(Vec3 vector) {
        return Vec3.createVectorHelper(vector.xCoord, vector.yCoord, vector.zCoord);
    }
}
