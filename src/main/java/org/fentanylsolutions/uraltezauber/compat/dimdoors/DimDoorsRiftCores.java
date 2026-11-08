package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import org.dimdev.dimdoors.api.DimDoorsClient;

/** Client side: lights up nearby rift cores, as Dimensional Doors' own rift tools do on a miss. */
public final class DimDoorsRiftCores {

    public static void highlight() {
        DimDoorsClient.highlightRiftCores();
    }

    private DimDoorsRiftCores() {}
}
