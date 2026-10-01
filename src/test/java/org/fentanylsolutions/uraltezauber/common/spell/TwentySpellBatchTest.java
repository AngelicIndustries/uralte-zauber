package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.*;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.Properties;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

@RunWith(Parameterized.class)
public class TwentySpellBatchTest {

    private static SpellSnapshot snapshot;
    private static JsonObject sounds;
    private static Properties lang;
    private final String id, tier, element;
    private final int cost, charge, cooldown;

    public TwentySpellBatchTest(String id, int cost, int charge, int cooldown, String tier, String element) {
        this.id = id;
        this.cost = cost;
        this.charge = charge;
        this.cooldown = cooldown;
        this.tier = tier;
        this.element = element;
    }

    @Parameterized.Parameters(name = "{0}")
    public static Collection<Object[]> data() {
        return Arrays.asList(
            new Object[][] { { "spectral_pathway", 40, 15, 300, "advanced", "sorcery" },
                { "phase_step", 35, 0, 40, "advanced", "sorcery" },
                { "vanishing_box", 45, 10, 70, "advanced", "sorcery" }, { "decoy", 40, 10, 200, "advanced", "sorcery" },
                { "conjure_armour", 45, 10, 50, "advanced", "sorcery" },
                { "greater_heal", 15, 10, 40, "advanced", "healing" },
                { "healing_aura", 35, 15, 150, "advanced", "healing" },
                { "forcefield", 45, 15, 200, "advanced", "healing" },
                { "ironflesh", 30, 15, 100, "advanced", "healing" },
                { "transience", 50, 15, 100, "advanced", "healing" },
                { "arcane_jammer", 30, 5, 50, "advanced", "healing" },
                { "group_heal", 35, 10, 150, "advanced", "healing" }, { "meteor", 100, 20, 200, "master", "fire" },
                { "fire_breath", 15, 15, 70, "master", "fire" }, { "summon_phoenix", 150, 20, 400, "master", "fire" },
                { "ice_age", 70, 20, 250, "master", "ice" }, { "wall_of_frost", 15, 15, 70, "master", "ice" },
                { "summon_ice_giant", 100, 20, 400, "master", "ice" }, { "hailstorm", 75, 20, 300, "master", "ice" },
                { "thunderstorm", 100, 20, 250, "master", "lightning" } });
    }

    @BeforeClass
    public static void load() {
        ClassLoader loader = TwentySpellBatchTest.class.getClassLoader();
        snapshot = new SpellDataLoader(loader, BuiltInSpellProperties.createRegistry())
            .load(new File("build/nonexistent-batch-overrides"));
        try (var input = loader.getResourceAsStream("assets/uraltezauber/sounds.json");
            var translation = loader.getResourceAsStream("assets/uraltezauber/lang/en_US.lang")) {
            sounds = new JsonParser().parse(new InputStreamReader(input, StandardCharsets.UTF_8))
                .getAsJsonObject();
            lang = new Properties();
            lang.load(new InputStreamReader(translation, StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    public void officialBalanceAndPlayableDefaults() {
        var definition = snapshot.require(new ResourceLocation("uraltezauber", id));
        assertEquals(cost, definition.getManaCost());
        assertEquals(charge, definition.getChargeUpTicks());
        assertEquals(cooldown, definition.getCooldownTicks());
        assertEquals(
            tier,
            definition.getTier()
                .name()
                .toLowerCase(java.util.Locale.ROOT));
        assertEquals(
            element,
            definition.getElement()
                .name()
                .toLowerCase(java.util.Locale.ROOT));
        assertTrue(definition.isAvailableFrom(SpellAvailability.WANDS));
        assertTrue(definition.isAvailableFrom(SpellAvailability.COMMANDS));
    }

    @Test
    public void iconNameDescriptionAndCastAudioArePresent() {
        assertNotNull(
            getClass().getClassLoader()
                .getResource("assets/uraltezauber/textures/spells/" + id + ".png"));
        assertFalse(
            lang.getProperty("spell.uraltezauber." + id, "")
                .trim()
                .isEmpty());
        assertFalse(
            lang.getProperty("spell.uraltezauber." + id + ".desc", "")
                .trim()
                .isEmpty());
        String[] events = id.equals("fire_breath") || id.equals("wall_of_frost")
            ? new String[] { ".start", ".loop", ".end" }
            : new String[] { "" };
        for (String event : events) {
            String key = "spell." + id + event;
            assertTrue(key, sounds.has(key));
            for (var sound : sounds.getAsJsonObject(key)
                .getAsJsonArray("sounds")) {
                String name = sound.isJsonPrimitive() ? sound.getAsString()
                    : sound.getAsJsonObject()
                        .get("name")
                        .getAsString();
                if (name.startsWith("uraltezauber:")) assertNotNull(
                    name,
                    getClass().getClassLoader()
                        .getResource(
                            "assets/uraltezauber/sounds/" + name.substring("uraltezauber:".length()) + ".ogg"));
            }
        }
    }
}
