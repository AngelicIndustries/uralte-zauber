package industries.angelic.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import net.minecraft.util.Vec3;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public class PacketSpellRayEffectTest {

    @Test
    public void instantRaysKeepTheirPowerWithoutAHeldSession() {
        var trace = new SpellRayTrace(Vec3.createVectorHelper(1, 2, 3), Vec3.createVectorHelper(0, 0, 1), null, 10);
        assertEquals(1, SpellCasting.rayScale(0), 0);
        assertEquals(3, SpellCasting.rayScale(64), 0);
        float scale = SpellCasting.rayScale(4);
        org.junit.Assert.assertTrue(scale > 1 && scale < 3);
        for (var id : java.util.Arrays.asList(
            SpellIds.POISON,
            SpellIds.WITHER,
            SpellIds.ARC,
            SpellIds.CHAIN_LIGHTNING,
            SpellIds.PARALYSIS,
            SpellIds.DISINTEGRATION,
            SpellIds.FREEZE,
            SpellIds.SNARE)) {
            var packet = new PacketSpellRayEffect(id, trace, null, scale);
            var bytes = io.netty.buffer.Unpooled.buffer();
            try {
                packet.toBytes(bytes);
                var received = new PacketSpellRayEffect();
                received.fromBytes(bytes);
                assertEquals(id, received.validatedEffectId());
                assertEquals(scale, received.scale(), 0);
            } finally {
                bytes.release();
            }
        }
    }

    @Test
    public void sigilKeepsThePointOfImpactAfterTheTargetMoves() {
        var sigil = new industries.angelic.uraltezauber.common.entity.EntityFireSigil(null);
        var target = new net.minecraft.entity.monster.EntityZombie(null);
        sigil.setPosition(2, 4, 8);
        target.setPosition(3.25, 4, 7.5);
        double height = target.height / 2;
        var trace = sigil.strikeTo(target);
        target.setPosition(10, 5, 2);
        var packet = new PacketSpellRayEffect(SpellIds.FIRE_SIGIL, trace, null, 2);
        assertEquals(SpellIds.FIRE_SIGIL, packet.validatedEffectId());
        assertEquals(-1, packet.targetEntityId());
        assertEquals(3.25, trace.getEnd().xCoord, .0001);
        assertEquals(4 + height, trace.getEnd().yCoord, .0001);
        assertEquals(7.5, trace.getEnd().zCoord, .0001);
    }

    @Test
    public void acceptsBoundedNormalizedRay() {
        PacketSpellRayEffect packet = new PacketSpellRayEffect(
            SpellIds.FREEZE,
            new SpellRayTrace(Vec3.createVectorHelper(1, 2, 3), Vec3.createVectorHelper(0, 0, 1), null, 10));

        assertEquals(SpellIds.FREEZE, packet.validatedEffectId());
        assertEquals(10, packet.distance(), 0);
        assertEquals(-1, packet.casterEntityId());
        assertEquals(-1, packet.targetEntityId());
    }

    @Test
    public void rayScaleSurvivesTransitAndRejectsInvalidValues() {
        var packet = new PacketSpellRayEffect(
            SpellIds.FIRE_BREATH,
            new SpellRayTrace(Vec3.createVectorHelper(1, 2, 3), Vec3.createVectorHelper(0, 0, 1), null, 10));
        var bytes = io.netty.buffer.Unpooled.buffer();
        try {
            packet.toBytes(bytes);
            int offset = bytes.writerIndex() - 4;
            bytes.setFloat(offset, 2.5F);
            var received = new PacketSpellRayEffect();
            received.fromBytes(bytes.duplicate());
            assertEquals(SpellIds.FIRE_BREATH, received.validatedEffectId());
            assertEquals(2.5F, received.scale(), 0);
            for (float bad : new float[] { 0, Float.NaN, Float.POSITIVE_INFINITY, 3.1F }) {
                bytes.setFloat(offset, bad);
                received.fromBytes(bytes.duplicate());
                assertNull(received.validatedEffectId());
            }
        } finally {
            bytes.release();
        }
    }

    @Test
    public void rejectsExcessiveVisualDistance() {
        PacketSpellRayEffect packet = new PacketSpellRayEffect(
            SpellIds.FREEZE,
            new SpellRayTrace(Vec3.createVectorHelper(0, 0, 0), Vec3.createVectorHelper(0, 0, 1), null, 257));

        assertNull(packet.validatedEffectId());
    }
}
