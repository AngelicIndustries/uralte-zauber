package org.fentanylsolutions.uraltezauber.api.transportation;

import java.util.List;
import java.util.Objects;

/**
 * Shared client/server destination targeting for the Ancient Compass.
 */
public final class TransportationTargeting {

    public static TransportationDestination findAimedAt(List<TransportationDestination> destinations, int dimension,
        double eyeX, double eyeY, double eyeZ, double lookX, double lookY, double lookZ) {
        Objects.requireNonNull(destinations, "destinations");
        double lookLength = length(lookX, lookY, lookZ);
        if (lookLength < 1.0E-7) {
            return null;
        }

        TransportationDestination selected = null;
        double selectedAngle = Double.POSITIVE_INFINITY;
        for (TransportationDestination destination : destinations) {
            if (destination == null || destination.getDimension() != dimension) {
                continue;
            }
            double directionX = destination.getX() + 0.5 - eyeX;
            double directionY = destination.getY() + 0.5 - eyeY;
            double directionZ = destination.getZ() + 0.5 - eyeZ;
            double distance = length(directionX, directionY, directionZ);
            if (distance < 1.0E-7) {
                continue;
            }
            double cosine = (directionX * lookX + directionY * lookY + directionZ * lookZ) / (distance * lookLength);
            double angle = Math.acos(Math.max(-1, Math.min(1, cosine)));
            if (angle < iconAngularSize(distance) && angle < selectedAngle) {
                selected = destination;
                selectedAngle = angle;
            }
        }
        return selected;
    }

    public static double iconAngularSize(double distance) {
        return 0.05 + 2 / (Math.max(0, distance) + 5);
    }

    public static double lookDeviationAngle(TransportationDestination destination, double eyeX, double eyeY,
        double eyeZ, double lookX, double lookY, double lookZ) {
        Objects.requireNonNull(destination, "destination");
        double directionX = destination.getX() + 0.5 - eyeX;
        double directionY = destination.getY() + 0.5 - eyeY;
        double directionZ = destination.getZ() + 0.5 - eyeZ;
        double divisor = length(directionX, directionY, directionZ) * length(lookX, lookY, lookZ);
        if (divisor < 1.0E-7) {
            return Double.POSITIVE_INFINITY;
        }
        double cosine = (directionX * lookX + directionY * lookY + directionZ * lookZ) / divisor;
        return Math.acos(Math.max(-1, Math.min(1, cosine)));
    }

    private static double length(double x, double y, double z) {
        return Math.sqrt(x * x + y * y + z * z);
    }

    private TransportationTargeting() {}
}
