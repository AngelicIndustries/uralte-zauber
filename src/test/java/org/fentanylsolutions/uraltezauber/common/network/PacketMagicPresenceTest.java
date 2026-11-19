package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketMagicPresenceTest {

    @Test
    public void whatIsSensedArrivesWhole() {
        PacketMagicPresence sent = new PacketMagicPresence();
        sent.entityId = 42;
        for (int i = 0; i < sent.affinity.length; i++) sent.affinity[i] = 1 + i / 10.0;
        sent.stamina = 37.5;
        sent.maxStamina = 100;
        sent.composure = 12;
        sent.maxComposure = 100;
        ByteBuf buffer = Unpooled.buffer();
        sent.toBytes(buffer);
        PacketMagicPresence received = new PacketMagicPresence();
        received.fromBytes(buffer);
        assertEquals(42, received.getEntityId());
        assertArrayEquals(sent.affinity, received.affinity, 1.0E-12);
        assertEquals(37.5, received.stamina, 1.0E-12);
        assertEquals(100, received.maxStamina, 1.0E-12);
        assertEquals(12, received.composure, 1.0E-12);
        assertEquals(100, received.maxComposure, 1.0E-12);
    }
}
