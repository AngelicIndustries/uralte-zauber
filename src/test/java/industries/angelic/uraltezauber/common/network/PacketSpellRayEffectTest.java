package industries.angelic.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import net.minecraft.util.Vec3;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public class PacketSpellRayEffectTest {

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
    public void rejectsExcessiveVisualDistance() {
        PacketSpellRayEffect packet = new PacketSpellRayEffect(
            SpellIds.FREEZE,
            new SpellRayTrace(Vec3.createVectorHelper(0, 0, 0), Vec3.createVectorHelper(0, 0, 1), null, 257));

        assertNull(packet.validatedEffectId());
    }
}
