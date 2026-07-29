package org.fentanylsolutions.uraltezauber.api.spell.casting;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;

public enum SpellCastSource {

    COMMAND(SpellAvailability.COMMANDS),
    DISPENSER(SpellAvailability.DISPENSERS),
    NPC(SpellAvailability.NPCS),
    OTHER(null),
    SCROLL(SpellAvailability.SCROLL),
    WAND(SpellAvailability.WANDS);

    private final SpellAvailability availability;

    SpellCastSource(SpellAvailability availability) {
        this.availability = availability;
    }

    public boolean isEnabledFor(SpellDefinition definition) {
        return availability == null || definition.isAvailableFrom(availability);
    }
}
