package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.fentanylsolutions.uraltezauber.api.transportation.TransportationDestination;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketTransportationEffectTest {

    @Test
    public void roundTripPreservesDestinationAndDismountEntity() {
        PacketTransportationEffect outgoing = new PacketTransportationEffect(
            new TransportationDestination(0, 12, 70, -34),
            42);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);
        PacketTransportationEffect packet = new PacketTransportationEffect();
        packet.fromBytes(buffer);

        assertTrue(packet.isValid());
        assertEquals(12, packet.x());
        assertEquals(70, packet.y());
        assertEquals(-34, packet.z());
        assertEquals(42, packet.dismountEntityId());
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    public void rejectsOutOfBoundsCoordinatesAndInvalidEntityId() {
        PacketTransportationEffect packet = new PacketTransportationEffect(
            new TransportationDestination(0, 0, 64, 0),
            -1);
        ByteBuf buffer = Unpooled.buffer();
        packet.toBytes(buffer);
        buffer.setInt(8, TransportationDestination.MAX_Y + 1);
        packet.fromBytes(buffer);
        assertFalse(packet.isValid());

        packet = new PacketTransportationEffect(new TransportationDestination(0, 0, 64, 0), -2);
        assertFalse(packet.isValid());
    }
}
