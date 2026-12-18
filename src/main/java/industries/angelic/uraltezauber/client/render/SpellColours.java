package industries.angelic.uraltezauber.client.render;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.client.particle.ReadySpellParticles;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

/**
 * The canon colours: each element's, for its symbol, and each spell's, a colour and the glow it fades to, for its name,
 * the particles around a wand ready to cast it, and the marks where it would strike. They come from
 * {@code spell_colours.json}; a spell it does not name takes its element's colour, glowing towards white.
 */
public final class SpellColours implements IResourceManagerReloadListener {

    private static final SpellColours INSTANCE = new SpellColours();
    private static final ResourceLocation FILE = new ResourceLocation(UralteZauber.MODID, "spell_colours.json");
    private static final Map<MagicElement, float[]> ELEMENTS = new EnumMap<>(MagicElement.class);
    private static final Map<String, float[][]> SPELLS = new HashMap<>();
    /** Eldorn's second colour: its electric spells take it, its fire spells Eldorn's own. */
    private static float[] electric = { 1, 1, 1 };
    /** How far a spell's glow is from its colour towards white, unless the file says otherwise. */
    private static final float GLOW = 0.55F;

    public static void init() {
        IResourceManager resources = Minecraft.getMinecraft()
            .getResourceManager();
        if (resources instanceof IReloadableResourceManager reloadable) reloadable.registerReloadListener(INSTANCE);
        INSTANCE.onResourceManagerReload(resources);
    }

    /** The element's colour, red, green and blue from 0 to 1. Do not change the array. */
    public static float[] element(MagicElement element) {
        float[] colour = ELEMENTS.get(element);
        return colour != null ? colour : new float[] { 1, 1, 1 };
    }

    /** The colour of Eldorn's electric half: its lightning spells, and the bolt in its symbol. */
    public static float[] electric() {
        return electric;
    }

    /** The element's colour, as the font draws it: 0xRRGGBB. */
    public static int rgb(MagicElement element) {
        float[] colour = element(element);
        return Math.round(colour[0] * 255) << 16 | Math.round(colour[1] * 255) << 8 | Math.round(colour[2] * 255);
    }

    /** The spell's colour. Do not change the array. */
    public static float[] colour(ResourceLocation spell) {
        return of(spell)[0];
    }

    /** The spell's glow, its colour towards white. Do not change the array. */
    public static float[] glow(ResourceLocation spell) {
        return of(spell)[1];
    }

    /** The colour of a spell, as the font draws it: 0xRRGGBB. */
    public static int rgb(ResourceLocation spell) {
        float[] colour = colour(spell);
        return Math.round(colour[0] * 255) << 16 | Math.round(colour[1] * 255) << 8 | Math.round(colour[2] * 255);
    }

    /** The spell's colour and its glow, as the wand's particles fade from one to the other. */
    public static ReadySpellParticles.Palette palette(ResourceLocation spell) {
        float[][] both = of(spell);
        return new ReadySpellParticles.Palette(both[0][0], both[0][1], both[0][2], both[1][0], both[1][1], both[1][2]);
    }

    private static float[][] of(ResourceLocation spell) {
        float[][] named = spell == null ? null : SPELLS.get(spell.toString());
        if (named != null) return named;
        SpellDefinition definition = spell == null ? null
            : SpellDataManager.current()
                .get(spell);
        // Eldorn is two colours: electric for lightning, its own for fire
        float[] colour = definition != null && definition.getElement() == SpellElement.LIGHTNING ? electric
            : element(MagicElement.of(definition == null ? null : definition.getElement()));
        float[] glow = new float[3];
        for (int i = 0; i < 3; i++) glow[i] = colour[i] + (1 - colour[i]) * GLOW;
        return new float[][] { colour, glow };
    }

    @Override
    public void onResourceManagerReload(IResourceManager resources) {
        ELEMENTS.clear();
        SPELLS.clear();
        try (Reader reader = new InputStreamReader(
            resources.getResource(FILE)
                .getInputStream(),
            StandardCharsets.UTF_8)) {
            JsonObject root = new JsonParser().parse(reader)
                .getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("elements")
                .entrySet()) {
                MagicElement element = MagicElement.fromName(entry.getKey());
                if (element != null) ELEMENTS.put(
                    element,
                    parse(
                        entry.getValue()
                            .getAsString()));
            }
            if (root.has("electric")) electric = parse(
                root.get("electric")
                    .getAsString());
            if (root.has("spells")) for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("spells")
                .entrySet()) {
                    JsonObject spell = entry.getValue()
                        .getAsJsonObject();
                    float[] colour = parse(
                        spell.get("colour")
                            .getAsString());
                    float[] glow = spell.has("glow") ? parse(
                        spell.get("glow")
                            .getAsString())
                        : colour;
                    SPELLS.put(entry.getKey(), new float[][] { colour, glow });
                }
        } catch (Exception error) {
            UralteZauber.LOG.error("Could not read {}", FILE, error);
        }
    }

    /** "#RRGGBB" as red, green and blue from 0 to 1. */
    static float[] parse(String hex) {
        int value = Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16);
        return new float[] { (value >> 16 & 0xFF) / 255F, (value >> 8 & 0xFF) / 255F, (value & 0xFF) / 255F };
    }

    private SpellColours() {}
}
