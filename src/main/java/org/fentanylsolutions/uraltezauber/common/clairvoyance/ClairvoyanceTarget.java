package org.fentanylsolutions.uraltezauber.common.clairvoyance;

import com.github.bsideup.jabel.Desugar;

/** One persistent destination remembered by the Clairvoyance spell. */
@Desugar
public record ClairvoyanceTarget(int dimension, int x, int y, int z) {

    public static final int MIN_Y = 0;
    public static final int MAX_Y = 255;
    private static final int WORLD_BORDER = 30_000_000;

    public ClairvoyanceTarget {
        if (!isValid(x, y, z)) {
            throw new IllegalArgumentException("Clairvoyance target is outside the supported world bounds");
        }
    }

    public static boolean isValid(int x, int y, int z) {
        return x >= -WORLD_BORDER && x < WORLD_BORDER
            && z >= -WORLD_BORDER
            && z < WORLD_BORDER
            && y >= MIN_Y
            && y <= MAX_Y;
    }
}
