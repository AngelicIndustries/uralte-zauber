package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class FirestormBehaviorTest {

    @Test
    public void innerSafeRingAndOuterRadiusNeverReceiveTerrainFire() {
        assertFalse(FirestormBehavior.terrainBand(1.5, 6));
        assertTrue(FirestormBehavior.terrainBand(2, 6));
        assertFalse(FirestormBehavior.terrainBand(6, 6));
    }

    @Test
    public void ignitesTargetsWithoutImmediateDamageAndNeverIgnitesOwner() {
        var world = new SpellTestWorld();
        var owner = new RecordingPig(world);
        var target = new RecordingPig(world);
        var definition = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
            .load(new java.io.File("build/no-firestorm-overrides"))
            .require(SpellIds.FIRESTORM);
        var context = new SpellCastContext(
            owner,
            ResolvedSpellProfile.resolve(definition, SpellModifiers.empty()),
            SpellCastSource.WAND);
        FirestormBehavior.ignite(context, target, 15);
        assertEquals(15, target.burn);
        assertEquals(10, target.getHealth(), 0);
        FirestormBehavior.ignite(context, owner, 15);
        assertEquals(0, owner.burn);
    }

    private static final class RecordingPig extends EntityPig {

        int burn;

        RecordingPig(SpellTestWorld world) {
            super(world);
        }

        @Override
        public void setFire(int seconds) {
            burn = seconds;
        }
    }
}
