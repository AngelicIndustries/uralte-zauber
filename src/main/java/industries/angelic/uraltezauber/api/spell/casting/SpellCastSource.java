package industries.angelic.uraltezauber.api.spell.casting;

import industries.angelic.uraltezauber.api.spell.SpellAvailability;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;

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
