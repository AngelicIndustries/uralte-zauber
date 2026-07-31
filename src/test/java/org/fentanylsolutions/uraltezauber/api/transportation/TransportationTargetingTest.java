package org.fentanylsolutions.uraltezauber.api.transportation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

public class TransportationTargetingTest {

    @Test
    public void selectsTheSmallestSameDimensionLookDeviation() {
        TransportationDestination direct = new TransportationDestination(0, 10, 0, 0);
        TransportationDestination nearbyOffset = new TransportationDestination(0, 10, 1, 0);
        TransportationDestination otherDimension = new TransportationDestination(-1, 5, 0, 0);

        TransportationDestination selected = TransportationTargeting
            .findAimedAt(Arrays.asList(nearbyOffset, otherDimension, direct), 0, 0.5, 0.5, 0.5, 1, 0, 0);

        assertEquals(direct, selected);
    }

    @Test
    public void returnsNullWhenNoMarkerIsInsideTheAngularSelectionArea() {
        TransportationDestination behind = new TransportationDestination(0, 10, 0, 0);
        TransportationDestination wrongDimension = new TransportationDestination(-1, -10, 0, 0);

        assertNull(
            TransportationTargeting.findAimedAt(Arrays.asList(behind, wrongDimension), 0, 0.5, 0.5, 0.5, -1, 0, 0));
        assertNull(TransportationTargeting.findAimedAt(Arrays.asList(behind), 0, 0.5, 0.5, 0.5, 0, 0, 0));
    }

    @Test
    public void distantMarkersHaveAStableSmallerAngularSize() {
        assertTrue(TransportationTargeting.iconAngularSize(10) > TransportationTargeting.iconAngularSize(100));
        assertTrue(TransportationTargeting.iconAngularSize(100) > 0.05);
    }
}
