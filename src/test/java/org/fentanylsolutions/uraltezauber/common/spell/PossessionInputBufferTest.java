package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.*;

import org.junit.Test;

public class PossessionInputBufferTest {

    @Test
    public void packetBatchesKeepEachPredictedStepIncludingDirectionChanges() {
        var buffer = new PossessionInputBuffer();
        var forward = new PossessionMovement.Input(1, 0, 0, 0, false);
        var strafe = new PossessionMovement.Input(0, 1, 90, 0, false);
        var flight = new PossessionMovement.Input(1, 0, 180, -45, true);
        buffer.add(1, forward);
        assertSame(
            forward,
            buffer.poll(100)
                .input());
        assertNull(buffer.poll(101)); // Do not invent an extra held-input step in a packet gap.
        buffer.add(2, strafe);
        buffer.add(3, flight);
        var first = buffer.poll(102);
        var second = buffer.poll(102);
        assertEquals(2, first.sequence());
        assertSame(strafe, first.input());
        assertEquals(3, second.sequence());
        assertSame(flight, second.input());
        assertNull(buffer.poll(102));
    }

    @Test
    public void excessPacketsCannotIncreaseMovementRateOrLeaveAnUnboundedBacklog() {
        var buffer = new PossessionInputBuffer();
        var move = new PossessionMovement.Input(1, 0, 0, 0, false);
        for (int i = 1; i <= 100; i++) buffer.add(i, move);
        assertEquals(
            61,
            buffer.poll(0)
                .sequence()); // Only the newest forty inputs can remain queued.
        assertEquals(
            62,
            buffer.poll(0)
                .sequence());
        assertNull(buffer.poll(0));
        for (int tick = 1; tick <= 10; tick++) {
            assertEquals(
                62 + tick,
                buffer.poll(tick)
                    .sequence());
            assertNull(buffer.poll(tick));
        }
        buffer.clear();
        assertNull(buffer.poll(100));
        buffer.add(101, move);
        buffer.add(102, move);
        buffer.add(103, move);
        assertNotNull(buffer.poll(100));
        assertNotNull(buffer.poll(100));
        assertNull(buffer.poll(100)); // Even a long pause banks at most two steps.
    }
}
