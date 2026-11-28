package industries.angelic.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.DamageSource;

import org.junit.Test;

import industries.angelic.uraltezauber.api.damage.ISpellDamageSource;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataLoader;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;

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
