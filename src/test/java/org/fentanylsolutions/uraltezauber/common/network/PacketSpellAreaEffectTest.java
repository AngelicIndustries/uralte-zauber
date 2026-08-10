package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketSpellAreaEffectTest {

    @Test
    public void acceptsAndRoundTripsBoundedArea() {
        PacketSpellAreaEffect outgoing = new PacketSpellAreaEffect(SpellIds.INVIGORATING_PRESENCE, 1, 2, 3, 5);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        PacketSpellAreaEffect incoming = new PacketSpellAreaEffect();
        incoming.fromBytes(buffer);

        assertEquals(SpellIds.INVIGORATING_PRESENCE, incoming.validatedEffectId());
        assertEquals(1, incoming.x(), 0);
        assertEquals(2, incoming.y(), 0);
        assertEquals(3, incoming.z(), 0);
        assertEquals(5, incoming.radius(), 0);
    }

    @Test
    public void rejectsNonFiniteCoordinatesAndUnboundedRadius() {
        assertNull(new PacketSpellAreaEffect(SpellIds.INVIGORATING_PRESENCE, Double.NaN, 0, 0, 5).validatedEffectId());
        assertNull(new PacketSpellAreaEffect(SpellIds.INVIGORATING_PRESENCE, 0, 0, 0, 129).validatedEffectId());
    }
}
