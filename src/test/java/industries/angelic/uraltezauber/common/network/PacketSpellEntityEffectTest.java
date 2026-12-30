package industries.angelic.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketSpellEntityEffectTest {

    @Test
    public void preservesKnownEffectEntityAndCastOrigin() {
        PacketSpellEntityEffect outgoing = new PacketSpellEntityEffect(SpellIds.HEAL, 42, 1.25, 64, -3.5);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);
        PacketSpellEntityEffect packet = new PacketSpellEntityEffect();
        packet.fromBytes(buffer);

        assertEquals(SpellIds.HEAL, packet.validatedEffectId());
        assertEquals(42, packet.entityId());
        assertEquals(1, packet.scale(), 0);
        assertEquals(1.25, packet.x(), 0);
        assertEquals(64, packet.y(), 0);
        assertEquals(-3.5, packet.z(), 0);
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    public void preservesHealScaleAndRejectsInvalidValues() {
        ByteBuf bytes = Unpooled.buffer();
        new PacketSpellEntityEffect(SpellIds.GROUP_HEAL, 42, 1, 2, 3, 2.5F).toBytes(bytes);
        PacketSpellEntityEffect read = new PacketSpellEntityEffect();
        read.fromBytes(bytes);
        assertEquals(SpellIds.GROUP_HEAL, read.validatedEffectId());
        assertEquals(2.5F, read.scale(), 0);
        for (float bad : new float[] { .5F, 3.1F, Float.NaN, Float.POSITIVE_INFINITY }) {
            assertNull(new PacketSpellEntityEffect(SpellIds.HEAL, 42, 1, 2, 3, bad).validatedEffectId());
        }
    }

    @Test
    public void rejectsNonFiniteCastOrigin() {
        PacketSpellEntityEffect packet = new PacketSpellEntityEffect(SpellIds.LEAP, 42, 0, Double.NaN, 0);

        assertNull(packet.validatedEffectId());
    }
}
