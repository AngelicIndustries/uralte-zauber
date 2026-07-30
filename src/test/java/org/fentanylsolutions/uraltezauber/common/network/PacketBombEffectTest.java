package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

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
}
