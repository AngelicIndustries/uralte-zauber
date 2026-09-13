package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class AdvancedBeamBehaviorTest {

    @Test
    public void guardianHitsImmediatelyButRecastingCannotResetDamageOrAirInterval() {
        var world = new SpellTestWorld();
        var target = new EntityPig(world) {

            @Override
            public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
                setHealth(getHealth() - amount);
                return true;
            }
        };
        target.setAir(300);
        var behavior = new AdvancedBeamBehavior(true);
        var start = context(world, true, 1);
        float health = target.getHealth();
        behavior.apply(start, target);
        for (int cast = 0; cast < 20; cast++) behavior.apply(start, target);
        assertEquals(health - 5, target.getHealth(), .001);
        assertEquals(230, target.getAir());
        world.setTotalWorldTime(49);
        behavior.apply(start, target);
        assertEquals(health - 5, target.getHealth(), .001);
        assertEquals(230, target.getAir());
        var otherTarget = new EntityPig(world) {

            @Override
            public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
                setHealth(getHealth() - amount);
                return true;
            }
        };
        behavior.apply(start, otherTarget);
        assertEquals(otherTarget.getMaxHealth(), otherTarget.getHealth(), 0);
        behavior.apply(context(world, true, 1), otherTarget);
        assertEquals(otherTarget.getMaxHealth() - 5, otherTarget.getHealth(), .001);
        target.addPotionEffect(new PotionEffect(Potion.waterBreathing.id, 100));
        world.setTotalWorldTime(50);
        // The next hit follows elapsed world time, even halfway into a restarted channel.
        behavior
            .apply(new ContinuousSpellCastContext(start.getOrigin(), start.getProfile(), start.getSource(), 7), target);
        assertEquals(health - 10, target.getHealth(), .001);
        assertEquals(230, target.getAir());
    }

    @Test
    public void purificationBlindsAndDoublesItsUndeadDamageWithoutKnockback() {
        var world = new SpellTestWorld();
        var target = new EntityZombie(world) {

            @Override
            public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
                setHealth(getHealth() - amount);
                motionX = motionY = motionZ = 1;
                return true;
            }
        };
        target.motionX = .1;
        target.motionY = .2;
        target.motionZ = .3;
        float before = target.getHealth();
        var behavior = new AdvancedBeamBehavior(false);
        behavior.apply(context(world, false, 1), target);
        assertEquals(before, target.getHealth(), 0);
        behavior.apply(context(world, false, 10), target);
        assertEquals(before - 4, target.getHealth(), .001);
        assertEquals(
            60,
            target.getActivePotionEffect(Potion.blindness)
                .getDuration());
        assertEquals(.1, target.motionX, 0);
        assertEquals(.2, target.motionY, 0);
        assertEquals(.3, target.motionZ, 0);
    }

    private static ContinuousSpellCastContext context(SpellTestWorld world, boolean guardian, int tick) {
        var snapshot = new SpellDataLoader(
            AdvancedBeamBehaviorTest.class.getClassLoader(),
            BuiltInSpellProperties.createRegistry()).load(new File("build/nonexistent-beam-overrides"));
        var owner = new EntityPig(world);
        var definition = snapshot.require(guardian ? SpellIds.GUARDIAN_BEAM : SpellIds.RAY_OF_PURIFICATION);
        return new ContinuousSpellCastContext(
            SpellCastOrigin.entity(owner, OwnerIdentity.of(owner)),
            org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile
                .resolve(definition, SpellModifiers.empty()),
            SpellCastSource.WAND,
            tick);
    }
}
