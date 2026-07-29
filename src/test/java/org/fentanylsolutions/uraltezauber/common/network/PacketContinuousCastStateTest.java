package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketContinuousCastStateTest {

    @Test
    public void roundTripsValidatedCastingState() {
        PacketContinuousCastState outgoing = new PacketContinuousCastState(42, SpellIds.FLAME_RAY, true);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        PacketContinuousCastState incoming = new PacketContinuousCastState();
        incoming.fromBytes(buffer);

        assertEquals(SpellIds.FLAME_RAY, incoming.validatedSpellId());
        assertEquals(42, incoming.casterEntityId());
        assertTrue(incoming.isCasting());
        assertEquals(0, buffer.readableBytes());
    }
}
