package industries.angelic.uraltezauber.compat.enhancedvisuals;

import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.util.ResourceLocation;

import com.sonicjumper.enhancedvisuals.api.DamageStyle;
import com.sonicjumper.enhancedvisuals.api.EnhancedVisualsAPI;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellType;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

/**
 * What a spell's hit leaves on the screen, by its damage type and element: frost on the glass, an electric jolt,
 * Wald's spores, Raum's slipped picture, Nebel's dark splatter as color drains away, Lys's warm glare and Quell's blue
 * splatter. Fire spells leave the usual soot, and minions' arrows, which are not magic, their usual marks.
 */
public final class EnhancedVisualsMarks {

    private static final ResourceLocation[] FROST = new ResourceLocation[3];
    static {
        for (int i = 0; i < FROST.length; i++)
            FROST[i] = new ResourceLocation(UralteZauber.MODID, "textures/gui/frost_hit_" + i + ".png");
    }

    public static void init() {
        EnhancedVisualsAPI.registerDamageStyler(EnhancedVisualsMarks::style);
        EnhancedVisualsDamage.screenEffects = true;
    }

    /**
     * A spell landed on the player: heals, skins, wards and other blessings, whoever cast them, light the screen's
     * edges in the spell's colour for a moment.
     */
    public static void landed(ResourceLocation spell) {
        SpellDefinition definition = SpellDataManager.current()
            .get(spell);
        if (definition == null || definition.getType() != SpellType.BUFF && definition.getType() != SpellType.DEFENCE)
            return;
        EnhancedVisualsAPI.show(new DamageStyle().glow(SpellColours.rgb(spell), 1, 30));
    }

    private static DamageStyle style(String damageType, Set<String> tags, float amount) {
        String spell = null, type = null, element = null;
        for (String tag : tags) {
            if (tag.startsWith(EnhancedVisualsDamage.DAMAGE))
                type = tag.substring(EnhancedVisualsDamage.DAMAGE.length());
            else if (tag.startsWith(EnhancedVisualsDamage.ELEMENT))
                element = tag.substring(EnhancedVisualsDamage.ELEMENT.length());
            else if (spell == null) spell = tag;
        }
        if (type == null) return null;
        // A heavy hit shows fully; a graze still shows
        float strength = Math.min(1, 0.35F + amount / 10);
        switch (type) {
            case "fire":
                return null;
            case "shock":
                return new DamageStyle().mark("none")
                    .shock(spell == null ? 0xFFFFFF : SpellColours.rgb(new ResourceLocation(spell)), strength, 9)
                    .flash(strength * 0.5F, 3);
            case "frost":
                return new DamageStyle().mark("none")
                    .overlay(
                        FROST[ThreadLocalRandom.current()
                            .nextInt(FROST.length)],
                        0xFFFFFF,
                        strength,
                        100);
            default:
                break;
        }
        MagicElement magic = element == null ? null : MagicElement.fromName(element);
        if (magic == null) return null;
        int colour = SpellColours.rgb(magic);
        return switch (magic) {
            case WALD -> new DamageStyle().mark("spores")
                .color(colour);
            case RAUM -> new DamageStyle().mark("none")
                .slip(colour, strength, 40);
            case NEBEL -> new DamageStyle().mark("splatter")
                .color(0x1A1A1A)
                .drain(strength, 80);
            case LYS -> new DamageStyle().mark("none")
                .warmth(colour, strength * 0.4F, 30);
            case QUELL -> new DamageStyle().mark("splatter")
                .color(colour);
            case ELDORN -> new DamageStyle().mark("fire");
        };
    }

    private EnhancedVisualsMarks() {}
}
