package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketCycleHeldWandTest {

    @Test
    public void payloadContainsProtocolHandAndDirection() {
        PacketCycleHeldWand outgoing = new PacketCycleHeldWand(NetworkProtocol.VERSION, CastingHand.OFF_HAND, -1);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        assertEquals(Integer.BYTES + Byte.BYTES * 2, buffer.readableBytes());

        PacketCycleHeldWand incoming = new PacketCycleHeldWand();
        incoming.fromBytes(buffer);
        assertEquals(NetworkProtocol.VERSION, incoming.getProtocolVersion());
        assertEquals(CastingHand.OFF_HAND, incoming.getHand());
        assertEquals(-1, incoming.getDirection());
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    public void rejectsUnknownHandIdentifierDuringDecode() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(NetworkProtocol.VERSION);
        buffer.writeByte(127);
        buffer.writeByte(1);

        PacketCycleHeldWand incoming = new PacketCycleHeldWand();
        incoming.fromBytes(buffer);

        assertNull(incoming.getHand());
    }
}
