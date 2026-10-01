package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.*;

import org.junit.Test;

import io.netty.buffer.Unpooled;

public class PacketContainmentAnchorTest {

    @Test
    public void fixedSizePacketRoundTripsAndRejectsNonfiniteCoordinates() {
        var b = Unpooled.buffer();
        new PacketContainmentAnchor(-1, 2.5, 64, 3.5).toBytes(b);
        assertEquals(28, b.readableBytes());
        var copy = new PacketContainmentAnchor();
        copy.fromBytes(b);
        assertTrue(copy.valid());
        assertEquals(0, b.readableBytes());
        b.release();
        assertFalse(new PacketContainmentAnchor(0, Double.NaN, 1, 2).valid());
        assertFalse(new PacketContainmentAnchor(0, 1, 2, Double.POSITIVE_INFINITY).valid());
    }
}
