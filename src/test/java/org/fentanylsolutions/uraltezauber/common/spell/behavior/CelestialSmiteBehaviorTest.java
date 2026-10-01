package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class CelestialSmiteBehaviorTest {

    @Test
    public void strikesForEightWithoutKnockbackAndLeavesOwnerSafe() {
        var world = new SpellTestWorld();
        var owner = new Target(world);
        var target = new Target(world);
        var definition = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
            .load(new java.io.File("build/no-smite-overrides"))
            .require(SpellIds.CELESTIAL_SMITE);
        var context = new SpellCastContext(
            owner,
            ResolvedSpellProfile.resolve(definition, SpellModifiers.empty()),
            SpellCastSource.WAND);
        target.motionX = .1;
        target.motionY = .2;
        target.motionZ = .3;
        assertTrue(CelestialSmiteBehavior.strike(context, target));
        assertEquals(2, target.getHealth(), 0);
        assertEquals(10, target.fireSeconds);
        assertEquals(.1, target.motionX, 0);
        assertEquals(.2, target.motionY, 0);
        assertEquals(.3, target.motionZ, 0);
        assertFalse(CelestialSmiteBehavior.strike(context, owner));
        assertEquals(0, owner.fireSeconds);
    }

    @Test
    public void targetsTerrainThroughLivingBodiesAndItsClientEffectIsDispatched() {
        assertTrue(new CelestialSmiteBehavior().ignoreLivingEntities());
        assertTrue(
            org.fentanylsolutions.uraltezauber.client.particle.MasterSpellEffects.handles(SpellIds.CELESTIAL_SMITE));
        assertTrue(
            org.fentanylsolutions.uraltezauber.client.particle.MasterSpellEffects
                .handles(org.fentanylsolutions.uraltezauber.common.spell.SpellEffectIds.CELESTIAL_SCORCH));
    }

    private static final class Target extends EntityPig {

        int fireSeconds;

        Target(SpellTestWorld world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            setHealth(getHealth() - amount);
            motionX = motionY = motionZ = 1;
            return true;
        }

        @Override
        public void setFire(int seconds) {
            fireSeconds = seconds;
        }
    }
}
