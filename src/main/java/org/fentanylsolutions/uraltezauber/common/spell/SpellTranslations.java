package org.fentanylsolutions.uraltezauber.common.spell;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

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

    private SpellTranslations() {}
}
