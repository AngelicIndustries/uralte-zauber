package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketCastHeldWandTest {

    @Test
    public void directionIsReducedToASafeSignedInputAndRoundTrips() {
        for (float input : new float[] { -200, 0, 200, Float.NaN }) {
            var outgoing = new PacketCastHeldWand(NetworkProtocol.VERSION, CastingHand.MAIN_HAND, input);
            ByteBuf buffer = Unpooled.buffer();
            outgoing.toBytes(buffer);
            var incoming = new PacketCastHeldWand();
            incoming.fromBytes(buffer);
            assertEquals(Float.isFinite(input) ? (int) Math.signum(input) : 0, incoming.getStrafe());
            buffer.release();
        }
    }

    @Test
    public void payloadContainsProtocolVersionAndHand() {
        PacketCastHeldWand outgoing = new PacketCastHeldWand(NetworkProtocol.VERSION, CastingHand.OFF_HAND);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        assertEquals(Integer.BYTES + 2 * Byte.BYTES, buffer.readableBytes());

        PacketCastHeldWand incoming = new PacketCastHeldWand();
        incoming.fromBytes(buffer);
        assertEquals(NetworkProtocol.VERSION, incoming.getProtocolVersion());
        assertEquals(CastingHand.OFF_HAND, incoming.getHand());
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    public void rejectsUnknownHandIdentifierDuringDecode() {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeInt(NetworkProtocol.VERSION);
        buffer.writeByte(127);

        PacketCastHeldWand incoming = new PacketCastHeldWand();
        incoming.fromBytes(buffer);

        assertNull(incoming.getHand());
    }
}
