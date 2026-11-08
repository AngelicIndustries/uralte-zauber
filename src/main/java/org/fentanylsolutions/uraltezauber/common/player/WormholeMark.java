package org.fentanylsolutions.uraltezauber.common.player;

import com.github.bsideup.jabel.Desugar;

/**
 * The spot a Rift Wormhole cast marked, where the first of its pair of rifts will open, with the facing of a door
 * standing there.
 */
@Desugar
public record WormholeMark(int dimension, int x, int y, int z, int orientation) {}
