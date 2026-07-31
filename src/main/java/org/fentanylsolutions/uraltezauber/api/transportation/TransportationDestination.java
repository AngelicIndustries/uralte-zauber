package org.fentanylsolutions.uraltezauber.api.transportation;

import java.util.Objects;

/**
 * Immutable centre position of a valid transportation-stone circle.
 */
public final class TransportationDestination {

    public static final int MIN_COORDINATE = -30_000_000;
    public static final int MAX_COORDINATE = 30_000_000;
    public static final int MIN_Y = 0;
    public static final int MAX_Y = 255;

    private final int dimension;
    private final int x;
    private final int y;
    private final int z;

    public TransportationDestination(int dimension, int x, int y, int z) {
        if (!isValidCoordinate(x) || !isValidCoordinate(z) || y < MIN_Y || y > MAX_Y) {
            throw new IllegalArgumentException("Transportation destination is outside the valid world bounds");
        }
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public int getDimension() {
        return dimension;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public static boolean isValid(int x, int y, int z) {
        return isValidCoordinate(x) && isValidCoordinate(z) && y >= MIN_Y && y <= MAX_Y;
    }

    private static boolean isValidCoordinate(int coordinate) {
        return coordinate >= MIN_COORDINATE && coordinate <= MAX_COORDINATE;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof TransportationDestination other)) {
            return false;
        }
        return dimension == other.dimension && x == other.x && y == other.y && z == other.z;
    }

    @Override
    public int hashCode() {
        return Objects.hash(dimension, x, y, z);
    }

    @Override
    public String toString() {
        return "TransportationDestination{" + "dimension=" + dimension + ", x=" + x + ", y=" + y + ", z=" + z + '}';
    }
}
