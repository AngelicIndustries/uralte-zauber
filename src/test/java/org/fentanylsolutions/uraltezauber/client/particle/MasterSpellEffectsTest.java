package org.fentanylsolutions.uraltezauber.client.particle;

import static org.junit.Assert.*;

import net.minecraft.util.ResourceLocation;

import org.junit.Test;

public class MasterSpellEffectsTest {

    @Test
    public void areaPacketDispatchIncludesFirestormAndEveryExistingMasterArea() {
        for (String id : new String[] { "plague_of_darkness", "forests_curse", "shockwave", "font_of_mana",
            "lightning_hammer", "lightning_hammer_impact", "earthquake", "firestorm" })
            assertTrue(id, MasterSpellEffects.handles(new ResourceLocation("uraltezauber", id)));
        assertFalse(MasterSpellEffects.handles(new ResourceLocation("other:firestorm")));
        assertFalse(MasterSpellEffects.handles(null));
    }
}
