package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketCastHeldWandTest {

    @Test
    public void payloadContainsOnlyTheProtocolVersion() {
        PacketCastHeldWand outgoing = new PacketCastHeldWand(NetworkProtocol.VERSION);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        assertEquals(Integer.BYTES, buffer.readableBytes());

        PacketCastHeldWand incoming = new PacketCastHeldWand();
        incoming.fromBytes(buffer);
        assertEquals(NetworkProtocol.VERSION, incoming.getProtocolVersion());
        assertEquals(0, buffer.readableBytes());
    }
}
