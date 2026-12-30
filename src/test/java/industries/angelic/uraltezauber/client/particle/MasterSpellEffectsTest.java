package industries.angelic.uraltezauber.client.particle;

import static org.junit.Assert.*;

import net.minecraft.util.ResourceLocation;

import org.junit.Test;

public class MasterSpellEffectsTest {

    @Test
    public void areaPacketDispatchIncludesFirestormAndEveryExistingMasterArea() {
        for (String id : new String[] { "plague_of_darkness", "forests_curse", "shockwave", "font_of_mana",
            "lightning_hammer", "lightning_hammer_impact", "earthquake", "firestorm", "celestial_smite",
            "celestial_scorch" }) assertTrue(id, MasterSpellEffects.handles(new ResourceLocation("uraltezauber", id)));
        assertFalse(MasterSpellEffects.handles(new ResourceLocation("other:firestorm")));
        assertFalse(MasterSpellEffects.handles(null));
    }

    @Test
    public void pressureCrestReachesFullRangeBeforeItFadesAndNeverOvershoots() {
        double last = 0;
        for (int frame = 0; frame <= 48; frame++) {
            double now = EntityExpandingSphereFX.pressureFront(frame / 48.0);
            assertTrue(now >= last && now <= 1);
            last = now;
        }
        assertEquals(0, EntityExpandingSphereFX.pressureFront(0), 0);
        assertEquals(1, EntityExpandingSphereFX.pressureFront(.75), 0);
    }

    @Test
    public void debrisFollowsTheCircumferenceWithABudgetForEachParticleSetting() {
        assertEquals(12, EntityQuakeDebrisFX.samples(5, 0));
        assertEquals(24, EntityQuakeDebrisFX.samples(10, 0));
        assertEquals(48, EntityQuakeDebrisFX.samples(64, 0));
        assertEquals(24, EntityQuakeDebrisFX.samples(20, 1));
        assertEquals(12, EntityQuakeDebrisFX.samples(20, 2));
    }

    @Test
    public void curseFrontArrivesBeforeTheFadeAndScalesWithinTheParticleBudget() {
        for (double radius : new double[] { 5, 10, 16, 64 }) {
            assertEquals(0, CurseWaveFX.arrival(radius, 0), 0);
            assertTrue(CurseWaveFX.arrival(radius, .5) < CurseWaveFX.arrival(radius, 1));
            assertTrue(CurseWaveFX.arrival(radius, 1) <= 10);
            assertTrue(CurseWaveFX.samples(radius, 0) > CurseWaveFX.samples(radius, 1));
            assertTrue(CurseWaveFX.samples(radius, 1) > CurseWaveFX.samples(radius, 2));
        }
        assertTrue(CurseWaveFX.samples(5, 0) < CurseWaveFX.samples(10, 0));
        assertTrue(CurseWaveFX.samples(10, 0) < CurseWaveFX.samples(16, 0));
        assertEquals(CurseWaveFX.samples(16, 0), CurseWaveFX.samples(64, 0));
    }
}
