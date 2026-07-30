package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketPositionalContinuousCastStateTest {

    @Test
    public void roundTripsValidatedPositionAndSessionIdentity() {
        UUID sessionId = UUID.randomUUID();
        PacketPositionalContinuousCastState outgoing = new PacketPositionalContinuousCastState(
            sessionId,
            SpellIds.FLAME_RAY,
            1.25,
            64.5,
            -8.75,
            true);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        PacketPositionalContinuousCastState incoming = new PacketPositionalContinuousCastState();
        incoming.fromBytes(buffer);

        assertEquals(sessionId, incoming.sessionId());
        assertEquals(SpellIds.FLAME_RAY, incoming.validatedSpellId());
        assertEquals(1.25, incoming.x(), 0);
        assertEquals(64.5, incoming.y(), 0);
        assertEquals(-8.75, incoming.z(), 0);
        assertTrue(incoming.isCasting());
        assertEquals(0, buffer.readableBytes());
    }
}
