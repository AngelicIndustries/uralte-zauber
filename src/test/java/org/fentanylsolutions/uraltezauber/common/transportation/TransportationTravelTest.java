package org.fentanylsolutions.uraltezauber.common.transportation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import java.util.Collections;

import org.fentanylsolutions.uraltezauber.api.transportation.TransportationDestination;
import org.junit.Test;

public class TransportationTravelTest {

    @Test
    public void usesOnlyTheMostRecentDestinationWhenItsDimensionMatches() {
        TransportationDestination older = new TransportationDestination(0, 1, 64, 1);
        TransportationDestination newest = new TransportationDestination(0, 2, 65, 2);

        assertEquals(newest, TransportationTravel.mostRecentInDimension(Arrays.asList(older, newest), 0));
    }

    @Test
    public void doesNotFallBackToAnOlderDestinationInTheCurrentDimension() {
        TransportationDestination older = new TransportationDestination(0, 1, 64, 1);
        TransportationDestination newest = new TransportationDestination(-1, 2, 65, 2);

        assertNull(TransportationTravel.mostRecentInDimension(Arrays.asList(older, newest), 0));
        assertNull(TransportationTravel.mostRecentInDimension(Collections.emptyList(), 0));
    }
}
