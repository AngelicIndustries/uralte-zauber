package org.fentanylsolutions.uraltezauber.api.spell.casting;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.junit.Test;

public class SpellCastSourceTest {

    @Test
    public void commandCastingUsesDefinitionAvailability() {
        assertTrue(SpellCastSource.COMMAND.isEnabledFor(definition(true, true, true)));
        assertFalse(SpellCastSource.COMMAND.isEnabledFor(definition(false, true, true)));
    }

    @Test
    public void wandCastingUsesDefinitionAvailability() {
        assertTrue(SpellCastSource.WAND.isEnabledFor(definition(true, true, true)));
        assertFalse(SpellCastSource.WAND.isEnabledFor(definition(true, false, true)));
    }

    @Test
    public void scrollCastingUsesDefinitionAvailability() {
        assertTrue(SpellCastSource.SCROLL.isEnabledFor(definition(true, true, true)));
        assertFalse(SpellCastSource.SCROLL.isEnabledFor(definition(true, true, false)));
    }

    @Test
    public void futureEntityAndBlockSourcesAlreadyUseTheirDefinitionFlags() {
        assertTrue(SpellCastSource.NPC.isEnabledFor(definition(SpellAvailability.NPCS, true)));
        assertFalse(SpellCastSource.NPC.isEnabledFor(definition(SpellAvailability.NPCS, false)));
        assertTrue(SpellCastSource.DISPENSER.isEnabledFor(definition(SpellAvailability.DISPENSERS, true)));
        assertFalse(SpellCastSource.DISPENSER.isEnabledFor(definition(SpellAvailability.DISPENSERS, false)));
        assertTrue(SpellCastSource.OTHER.isEnabledFor(definition(SpellAvailability.WANDS, false)));
    }

    private static SpellDefinition definition(boolean commandsEnabled, boolean wandsEnabled, boolean scrollsEnabled) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        availability.put(SpellAvailability.COMMANDS, commandsEnabled);
        availability.put(SpellAvailability.WANDS, wandsEnabled);
        availability.put(SpellAvailability.SCROLL, scrollsEnabled);
        ResourceLocation id = new ResourceLocation("uraltezauber", "test");
        return new SpellDefinition(
            id,
            id,
            availability,
            SpellTier.NOVICE,
            SpellElement.MAGIC,
            SpellType.UTILITY,
            0,
            0,
            0,
            SpellProperties.empty());
    }

    private static SpellDefinition definition(SpellAvailability source, boolean enabled) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability candidate : SpellAvailability.values()) {
            availability.put(candidate, true);
        }
        availability.put(source, enabled);
        ResourceLocation id = new ResourceLocation("uraltezauber", "test");
        return new SpellDefinition(
            id,
            id,
            availability,
            SpellTier.NOVICE,
            SpellElement.MAGIC,
            SpellType.UTILITY,
            0,
            0,
            0,
            SpellProperties.empty());
    }
}
