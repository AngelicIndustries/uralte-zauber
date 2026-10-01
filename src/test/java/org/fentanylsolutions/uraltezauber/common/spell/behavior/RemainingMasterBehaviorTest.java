package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.potion.Potion;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.FlightMovement;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class RemainingMasterBehaviorTest {

    @Test
    public void vitalityAppliesBothEffectsAndNpcDoesNotRefreshFullBuffs() {
        var definitions = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
            .load(new File("build/no-remaining-overrides"));
        var target = new EntityPig(new SpellTestWorld());
        var profile = ResolvedSpellProfile.resolve(
            definitions.require(SpellIds.FONT_OF_VITALITY),
            SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.DURATION, 1.5)
                .build());
        var behavior = new ConfiguredBuffBehavior(
            new ConfiguredBuffBehavior.Effect(
                () -> Potion.field_76444_x,
                BuiltInSpellProperties.ABSORPTION_DURATION,
                BuiltInSpellProperties.ABSORPTION_STRENGTH),
            new ConfiguredBuffBehavior.Effect(
                () -> Potion.regeneration,
                BuiltInSpellProperties.REGENERATION_DURATION,
                BuiltInSpellProperties.REGENERATION_STRENGTH));
        var context = new SpellCastContext(target, profile, SpellCastSource.NPC);
        assertTrue(behavior.applyEffects(context, target));
        assertEquals(
            1800,
            target.getActivePotionEffect(Potion.field_76444_x)
                .getDuration());
        assertEquals(
            450,
            target.getActivePotionEffect(Potion.regeneration)
                .getDuration());
        assertEquals(
            1,
            target.getActivePotionEffect(Potion.field_76444_x)
                .getAmplifier());
        assertEquals(8, target.getAbsorptionAmount(), 0);
        assertFalse(behavior.applyEffects(context, target));
        target.removePotionEffect(Potion.regeneration.id);
        assertTrue(behavior.applyEffects(context, target));
    }

    @Test
    public void shockwaveProximityIsBoundedEvenWithSmallCustomRadius() {
        assertEquals(1, MasterAreaBehavior.proximity(0, 5), 0);
        assertEquals(1, MasterAreaBehavior.proximity(1, 5), 0);
        assertEquals(0.5, MasterAreaBehavior.proximity(3, 5), 0);
        assertEquals(0, MasterAreaBehavior.proximity(5, 5), 0);
        assertEquals(1, MasterAreaBehavior.proximity(0.5, 0.75), 0);
    }

    @Test
    public void flightLimitsInvalidOrExtremeJsonProfiles() {
        assertTrue(FlightMovement.supported(0.5, 0.05));
        assertFalse(FlightMovement.supported(Double.NaN, 0.05));
        assertFalse(FlightMovement.supported(0.5, Double.POSITIVE_INFINITY));
        assertFalse(FlightMovement.supported(1000, 0.05));
        assertFalse(FlightMovement.supported(0.5, -1));
    }
}
