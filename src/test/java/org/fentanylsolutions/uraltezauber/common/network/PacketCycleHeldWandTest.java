package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketCycleHeldWandTest {

    @Test
    public void payloadContainsOnlyProtocolAndDirection() {
        PacketCycleHeldWand outgoing = new PacketCycleHeldWand(NetworkProtocol.VERSION, -1);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        assertEquals(Integer.BYTES + Byte.BYTES, buffer.readableBytes());

        PacketCycleHeldWand incoming = new PacketCycleHeldWand();
        incoming.fromBytes(buffer);
        assertEquals(NetworkProtocol.VERSION, incoming.getProtocolVersion());
        assertEquals(-1, incoming.getDirection());
        assertEquals(0, buffer.readableBytes());
    }
}
