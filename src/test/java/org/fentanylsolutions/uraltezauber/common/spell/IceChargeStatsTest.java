package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellCastingAction;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.junit.Test;

public class IceChargeStatsTest {

    @Test
    public void resolvesOfficialValuesAndIndependentUpgradeChannels() {
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, 1.5)
            .multiply(BuiltInSpellModifiers.RANGE, 2)
            .multiply(BuiltInSpellModifiers.BLAST_RADIUS, 1.25)
            .build();
        IceChargeStats stats = IceChargeStats.resolve(profile(modifiers), iceShardDefinition());

        assertTrue(stats.isSupported());
        assertEquals(30, stats.getRange(), 0);
        assertEquals(6, stats.getDamage(), 0);
        assertEquals(3.75, stats.getEffectRadius(), 0);
        assertEquals(1.25, stats.getBlastMultiplier(), 0);
        assertEquals(10, stats.getIceShards());
        assertEquals(9, stats.getShardDamage(), 0);
        assertEquals(200, stats.getShardEffectDuration());
    }

    @Test
    public void rejectsUnsafeResolvedBounds() {
        assertFalse(new IceChargeStats(0, 4, 3, 120, 1, 100, 0, 10, 1, 6, 200, 0).isSupported());
        assertFalse(new IceChargeStats(15, 4, 65, 120, 1, 100, 0, 10, 1, 6, 200, 0).isSupported());
        assertFalse(new IceChargeStats(15, 4, 3, 120, 1, 100, 0, 257, 1, 6, 200, 0).isSupported());
        assertFalse(new IceChargeStats(15, 4, 3, 120, 1, 100, 0, 10, 17, 6, 200, 0).isSupported());
        assertFalse(new IceChargeStats(15, 4, 3, 120, 1, 100, 0, 10, 1, Double.MAX_VALUE, 200, 0).isSupported());
    }

    private static ResolvedSpellProfile profile(SpellModifiers modifiers) {
        SpellProperties properties = SpellProperties.builder()
            .put(BuiltInSpellProperties.RANGE, 15D)
            .put(BuiltInSpellProperties.DAMAGE, 4D)
            .put(BuiltInSpellProperties.EFFECT_RADIUS, 3D)
            .put(BuiltInSpellProperties.DIRECT_EFFECT_DURATION, 120)
            .put(BuiltInSpellProperties.DIRECT_EFFECT_STRENGTH, 1)
            .put(BuiltInSpellProperties.SPLASH_EFFECT_DURATION, 100)
            .put(BuiltInSpellProperties.SPLASH_EFFECT_STRENGTH, 0)
            .put(BuiltInSpellProperties.ICE_SHARDS, 10)
            .build();
        return ResolvedSpellProfile.resolve(definition(SpellIds.ICE_CHARGE, SpellTier.ADVANCED, properties), modifiers);
    }

    private static SpellDefinition iceShardDefinition() {
        SpellProperties properties = SpellProperties.builder()
            .put(BuiltInSpellProperties.DAMAGE, 6D)
            .put(BuiltInSpellProperties.EFFECT_DURATION, 200)
            .put(BuiltInSpellProperties.EFFECT_STRENGTH, 0)
            .build();
        return definition(SpellIds.ICE_SHARD, SpellTier.APPRENTICE, properties);
    }

    private static SpellDefinition definition(net.minecraft.util.ResourceLocation id, SpellTier tier,
        SpellProperties properties) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        return new SpellDefinition(
            id,
            id,
            SpellCastingAction.POINT,
            availability,
            tier,
            SpellElement.ICE,
            SpellType.PROJECTILE,
            20,
            0,
            30,
            properties);
    }
}
