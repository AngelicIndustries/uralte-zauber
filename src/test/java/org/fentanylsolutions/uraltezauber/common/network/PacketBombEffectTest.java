package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketBombEffectTest {

    @Test
    public void acceptsBoundedEffect() {
        PacketBombEffect packet = new PacketBombEffect(SpellIds.SMOKE_BOMB, 1, 2, 3, 1.5F);

        assertEquals(SpellIds.SMOKE_BOMB, packet.validatedEffectId());
        assertEquals(1, packet.x(), 0);
        assertEquals(2, packet.y(), 0);
        assertEquals(3, packet.z(), 0);
        assertEquals(1.5F, packet.blastMultiplier(), 0);
    }

    @Test
    public void rejectsNonFiniteCoordinatesAndExcessiveMultiplier() {
        assertNull(new PacketBombEffect(SpellIds.SMOKE_BOMB, Double.NaN, 0, 0, 1).validatedEffectId());
        assertNull(new PacketBombEffect(SpellIds.SMOKE_BOMB, 0, 0, 0, 17).validatedEffectId());
    }

    @Test
    public void roundTripsBoundedSecondaryTargetIds() {
        PacketBombEffect outgoing = new PacketBombEffect(SpellIds.SPARK_BOMB, 1, 2, 3, 1.5F, Arrays.asList(4, 8, 15));
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        PacketBombEffect incoming = new PacketBombEffect();
        incoming.fromBytes(buffer);

        assertEquals(SpellIds.SPARK_BOMB, incoming.validatedEffectId());
        org.junit.Assert.assertArrayEquals(new int[] { 4, 8, 15 }, incoming.secondaryTargetIds());
    }
}
