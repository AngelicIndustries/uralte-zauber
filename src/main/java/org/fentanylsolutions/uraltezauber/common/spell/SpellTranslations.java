package org.fentanylsolutions.uraltezauber.common.spell;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;

public final class SpellTranslations {

    public static String displayName(ResourceLocation spellId) {
        if (spellId == null) {
            return "";
        }
        String key = "spell." + spellId.getResourceDomain()
            + "."
            + spellId.getResourcePath()
                .replace('/', '.');
        return StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : spellId.toString();
    }

    public static String description(ResourceLocation spellId) {
        if (spellId == null) {
            return "";
        }
        String key = "spell." + spellId.getResourceDomain()
            + "."
            + spellId.getResourcePath()
                .replace('/', '.')
            + ".desc";
        return StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : displayName(spellId);
    }

    public static String elementFormatting(SpellElement element) {
        return switch (element) {
            case MAGIC -> "\u00A77";
            case FIRE -> "\u00A74";
            case ICE -> "\u00A7b";
            case LIGHTNING -> "\u00A73";
            case NECROMANCY -> "\u00A75";
            case EARTH -> "\u00A72";
            case SORCERY -> "\u00A7a";
            case HEALING -> "\u00A7e";
        };
    }

    private SpellTranslations() {}
}
