package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class DisintegrationBehaviorTest {

    @Test
    public void beamHasTypedFireDamageNoKnockbackAndOnlyDisintegratesOnKill() {
        var world = new SpellTestWorld();
        var caster = new EntityPig(world);
        var target = new RecordingPig(world);
        target.setHealth(10);
        target.motionX = .125;
        var definition = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
            .load(new File("build/no-fire-overrides"))
            .require(SpellIds.DISINTEGRATION);
        var context = new SpellCastContext(
            caster,
            ResolvedSpellProfile.resolve(definition, SpellModifiers.empty()),
            SpellCastSource.WAND);
        assertFalse(DisintegrationBehavior.applyHit(context, target));
        assertEquals(2, target.getHealth(), 0);
        assertEquals(10, target.burn);
        assertEquals(.125, target.motionX, 0);
        assertEquals(SpellDamageType.FIRE, ((ISpellDamageSource) target.source).getSpellDamageType());
        assertTrue(DisintegrationBehavior.applyHit(context, target));
        assertTrue(target.extinguished);
        assertFalse(DisintegrationBehavior.applyHit(context, caster));
        assertEquals(10, caster.getHealth(), 0);
    }

    private static final class RecordingPig extends EntityPig {

        DamageSource source;
        int burn;
        boolean extinguished;

        RecordingPig(SpellTestWorld world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            this.source = source;
            setHealth(getHealth() - amount);
            motionX = 1;
            return true;
        }

        @Override
        public void setFire(int seconds) {
            burn = seconds;
        }

        @Override
        public void extinguish() {
            extinguished = true;
        }
    }
}
