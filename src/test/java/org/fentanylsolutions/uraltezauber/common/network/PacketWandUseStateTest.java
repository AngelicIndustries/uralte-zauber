package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketWandUseStateTest {

    @Test
    public void roundTripsResolvedChargeState() {
        PacketWandUseState outgoing = new PacketWandUseState(SpellIds.CURE_EFFECTS, 10, true);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        PacketWandUseState incoming = new PacketWandUseState();
        incoming.fromBytes(buffer);

        assertEquals(SpellIds.CURE_EFFECTS, incoming.validatedSpellId());
        assertEquals(10, incoming.chargeTicks());
        assertTrue(incoming.isActive());
    }
}
