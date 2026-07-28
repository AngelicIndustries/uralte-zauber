package org.fentanylsolutions.uraltezauber.api.spell;

import static org.junit.Assert.assertEquals;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.junit.Test;

public class ResolvedSpellProfileTest {

    @Test
    public void resolvesSharedCastingValuesFromOneImmutableProfile() {
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.MANA_COST, 0.5)
            .multiply(BuiltInSpellModifiers.CHARGE_UP, 0.75)
            .multiply(BuiltInSpellModifiers.COOLDOWN, 0.6)
            .multiply(BuiltInSpellModifiers.PROGRESSION, 1.5)
            .multiply(BuiltInSpellModifiers.POTENCY, 1.25)
            .multiply(BuiltInSpellModifiers.MINION_COUNT, 1.5)
            .build();
        ResolvedSpellProfile profile = ResolvedSpellProfile.resolve(definition(), modifiers);

        assertEquals(2, profile.getManaCost());
        assertEquals(7, profile.getChargeUpTicks());
        assertEquals(12, profile.getCooldownTicks());
        assertEquals(7, profile.getProgression());
        assertEquals(3.75, profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY), 0);
        assertEquals(
            1,
            profile
                .scale(BuiltInSpellProperties.MINION_COUNT, BuiltInSpellModifiers.MINION_COUNT, SpellRounding.FLOOR));
        assertEquals(
            2,
            profile
                .scale(BuiltInSpellProperties.MINION_COUNT, BuiltInSpellModifiers.MINION_COUNT, SpellRounding.CEILING));
    }

    @Test
    public void discreteResolutionSaturatesInsteadOfOverflowing() {
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.COOLDOWN, Double.MAX_VALUE)
            .build();

        assertEquals(
            Integer.MAX_VALUE,
            ResolvedSpellProfile.resolve(definition(), modifiers)
                .getCooldownTicks());
    }

    private static SpellDefinition definition() {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        SpellProperties properties = SpellProperties.builder()
            .put(BuiltInSpellProperties.DAMAGE, 3D)
            .put(BuiltInSpellProperties.MINION_COUNT, 1)
            .build();
        return new SpellDefinition(
            new ResourceLocation("uraltezauber", "test"),
            new ResourceLocation("uraltezauber", "test"),
            availability,
            SpellTier.NOVICE,
            SpellElement.MAGIC,
            SpellType.PROJECTILE,
            5,
            10,
            20,
            properties);
    }
}
