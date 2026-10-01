package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.*;

import org.junit.Test;

import io.netty.buffer.Unpooled;

public class PacketChargeStateTest {

    @Test
    public void startAndStopPayloadsRoundTripAndRejectMalformedStates() {
        for (var message : new PacketChargeState[] { new PacketChargeState(12, 10, 2),
            new PacketChargeState(12, 0, 0) }) {
            var buffer = Unpooled.buffer();
            message.toBytes(buffer);
            var decoded = new PacketChargeState();
            decoded.fromBytes(buffer);
            assertTrue(decoded.valid());
            assertEquals(0, buffer.readableBytes());
            buffer.release();
        }
        assertFalse(new PacketChargeState(12, -1, 2).valid());
        assertFalse(new PacketChargeState(12, 20, Double.NaN).valid());
        assertFalse(new PacketChargeState(12, 0, 3).valid());
    }
}
