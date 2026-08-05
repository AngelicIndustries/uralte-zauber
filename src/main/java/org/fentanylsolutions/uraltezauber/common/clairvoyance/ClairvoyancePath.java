package org.fentanylsolutions.uraltezauber.common.clairvoyance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.github.bsideup.jabel.Desugar;

/** Immutable, packet-safe block path produced for one Clairvoyance cast. */
public final class ClairvoyancePath {

    /** Keeps the encoded payload below the legacy custom-payload ceiling. */
    public static final int MAX_PACKET_POINTS = 2_048;

    private final List<Point> points;

    public ClairvoyancePath(List<Point> points) {
        Objects.requireNonNull(points, "points");
        if (points.isEmpty() || points.size() > MAX_PACKET_POINTS) {
            throw new IllegalArgumentException("Clairvoyance path must contain 1-" + MAX_PACKET_POINTS + " points");
        }
        List<Point> copy = new ArrayList<>(points.size());
        for (Point point : points) {
            copy.add(Objects.requireNonNull(point, "point"));
        }
        this.points = Collections.unmodifiableList(copy);
    }

    public List<Point> points() {
        return points;
    }

    public Point finalPoint() {
        return points.get(points.size() - 1);
    }

    @Desugar
    public record Point(int x, int y, int z) {

        public Point {
            if (!ClairvoyanceTarget.isValid(x, y, z)) {
                throw new IllegalArgumentException("Clairvoyance path point is outside the supported world bounds");
            }
        }
    }
}
