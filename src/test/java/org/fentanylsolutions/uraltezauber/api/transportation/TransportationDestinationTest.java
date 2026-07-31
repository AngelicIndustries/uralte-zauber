package org.fentanylsolutions.uraltezauber.api.transportation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class TransportationDestinationTest {

    @Test
    public void equalityIncludesDimensionAndCoordinates() {
        TransportationDestination destination = new TransportationDestination(-1, 10, 64, -20);

        assertEquals(destination, new TransportationDestination(-1, 10, 64, -20));
        assertEquals(destination.hashCode(), new TransportationDestination(-1, 10, 64, -20).hashCode());
        assertNotEquals(destination, new TransportationDestination(0, 10, 64, -20));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsCoordinatesOutsideWorldBorder() {
        new TransportationDestination(0, TransportationDestination.MAX_COORDINATE + 1, 64, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsYOutsideBuildHeight() {
        new TransportationDestination(0, 0, TransportationDestination.MAX_Y + 1, 0);
    }
}
