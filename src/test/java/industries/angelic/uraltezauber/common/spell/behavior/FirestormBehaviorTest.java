package industries.angelic.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataLoader;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;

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
