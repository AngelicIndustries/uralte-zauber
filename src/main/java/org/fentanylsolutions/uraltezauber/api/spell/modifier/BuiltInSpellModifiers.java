package org.fentanylsolutions.uraltezauber.api.spell.modifier;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/**
 * Modifier channels understood by Uralte Zauber's built-in casting engine.
 */
public final class BuiltInSpellModifiers {

    public static final SpellModifierKey POTENCY = key("potency");
    public static final SpellModifierKey RANGE = key("range");
    public static final SpellModifierKey DURATION = key("duration");
    public static final SpellModifierKey BLAST_RADIUS = key("blast_radius");
    public static final SpellModifierKey KNOCKBACK = key("knockback");
    public static final SpellModifierKey COOLDOWN = key("cooldown");
    public static final SpellModifierKey MANA_COST = key("mana_cost");
    public static final SpellModifierKey CHARGE_UP = key("charge_up");
    public static final SpellModifierKey PROGRESSION = key("progression");
    public static final SpellModifierKey MINION_COUNT = key("minion_count");
    public static final SpellModifierKey MINION_HEALTH = key("minion_health");
    public static final SpellModifierKey MINION_LIFETIME = key("minion_lifetime");

    private static SpellModifierKey key(String path) {
        return new SpellModifierKey(new ResourceLocation(UralteZauber.MODID, path));
    }

    private BuiltInSpellModifiers() {}
}
