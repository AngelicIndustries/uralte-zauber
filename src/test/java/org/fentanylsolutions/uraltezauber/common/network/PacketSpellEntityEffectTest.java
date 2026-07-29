package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class PacketSpellEntityEffectTest {

    @Test
    public void acceptsKnownEffectAndEntity() {
        PacketSpellEntityEffect packet = new PacketSpellEntityEffect(SpellIds.HEAL, 42);

        assertEquals(SpellIds.HEAL, packet.validatedEffectId());
        assertEquals(42, packet.entityId());
    }
}
