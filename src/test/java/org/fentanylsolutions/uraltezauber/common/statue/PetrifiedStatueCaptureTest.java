package org.fentanylsolutions.uraltezauber.common.statue;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PetrifiedStatueCaptureTest {

    @Test
    public void choosesOfficialOneTwoOrThreeBlockColumn() {
        assertEquals(1, PetrifiedStatueCapture.partCount(0.9F, false));
        assertEquals(1, PetrifiedStatueCapture.partCount(1.8F, true));
        assertEquals(2, PetrifiedStatueCapture.partCount(1.8F, false));
        assertEquals(3, PetrifiedStatueCapture.partCount(2.5F, false));
        assertEquals(3, PetrifiedStatueCapture.partCount(12, false));
    }
}
