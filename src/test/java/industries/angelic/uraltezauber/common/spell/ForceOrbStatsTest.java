package industries.angelic.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellAvailability;
import industries.angelic.uraltezauber.api.spell.SpellCastingAction;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.SpellType;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.spell.property.SpellProperties;

public class ForceOrbStatsTest {

    @Test
    public void resolvesOfficialValuesAndIndependentUpgradeChannels() {
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, 1.5)
            .multiply(BuiltInSpellModifiers.RANGE, 2)
            .multiply(BuiltInSpellModifiers.BLAST_RADIUS, 1.5)
            .build();

        ForceOrbStats stats = ForceOrbStats.resolve(profile(modifiers));

        assertTrue(stats.isSupported());
        assertEquals(20, stats.getRange(), 0);
        assertEquals(6, stats.getDamage(), 0);
        assertEquals(6, stats.getBlastRadius(), 0);
        assertEquals(1.5, stats.getBlastMultiplier(), 0);
    }

    @Test
    public void rejectsUnsafeResolvedBounds() {
        assertFalse(new ForceOrbStats(0, 4, 4, 1).isSupported());
        assertFalse(new ForceOrbStats(10, Double.MAX_VALUE, 4, 1).isSupported());
        assertFalse(new ForceOrbStats(10, 4, 65, 1).isSupported());
        assertFalse(new ForceOrbStats(10, 4, 4, Double.NaN).isSupported());
    }

    private static ResolvedSpellProfile profile(SpellModifiers modifiers) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        SpellProperties properties = SpellProperties.builder()
            .put(BuiltInSpellProperties.RANGE, 10D)
            .put(BuiltInSpellProperties.DAMAGE, 4D)
            .put(BuiltInSpellProperties.BLAST_RADIUS, 4D)
            .build();
        SpellDefinition definition = new SpellDefinition(
            SpellIds.FORCE_ORB,
            SpellIds.FORCE_ORB,
            SpellCastingAction.POINT,
            availability,
            SpellTier.ADVANCED,
            SpellElement.SORCERY,
            SpellType.PROJECTILE,
            20,
            0,
            20,
            properties);
        return ResolvedSpellProfile.resolve(definition, modifiers);
    }
}
