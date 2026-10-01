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
public class RemainingSpellBatchTest {

    private static SpellSnapshot snapshot;
    private static JsonObject sounds;
    private static Properties lang;
    private final String id, tier, element;
    private final int cost, charge, cooldown;

    public RemainingSpellBatchTest(String id, int cost, int charge, int cooldown, String tier, String element) {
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
            // Each row independently pins the original balance tuple.
            new Object[][] { { "firestorm", 80, 20, 250, "master", "fire" },
                { "mirage", 40, 10, 200, "advanced", "sorcery" }, { "guardian_beam", 10, 0, 50, "advanced", "sorcery" },
                { "ray_of_purification", 10, 10, 40, "advanced", "healing" },
                { "arcane_lock", 50, 0, 100, "advanced", "sorcery" },
                { "containment", 40, 5, 60, "advanced", "sorcery" },
                { "vex_swarm", 50, 10, 200, "advanced", "sorcery" }, { "satiety", 40, 15, 50, "advanced", "healing" },
                { "greater_ward", 20, 10, 65, "advanced", "healing" },
                { "greater_telekinesis", 10, 0, 0, "advanced", "sorcery" },
                { "dragon_fireball", 30, 0, 40, "advanced", "necromancy" }, { "fangs", 40, 5, 60, "advanced", "earth" },
                { "withering_totem", 50, 20, 200, "advanced", "necromancy" },
                { "radiant_totem", 40, 15, 175, "advanced", "healing" },
                { "curse_of_undeath", 40, 10, 100, "advanced", "necromancy" },
                { "remove_curse", 50, 20, 80, "advanced", "healing" },
                { "curse_of_enfeeblement", 60, 20, 150, "master", "necromancy" },
                { "shulker_bullet", 25, 0, 40, "advanced", "necromancy" },
                { "stormcloud", 60, 10, 150, "advanced", "lightning" },
                { "paralysis", 20, 10, 60, "advanced", "lightning" }, { "frost_step", 50, 0, 250, "advanced", "ice" },
                { "permafrost", 10, 10, 40, "advanced", "ice" }, { "disintegration", 35, 0, 40, "advanced", "fire" },
                { "combustion_rune", 30, 0, 50, "advanced", "fire" }, { "grapple", 5, 0, 0, "apprentice", "earth" },
                { "frost_barrier", 20, 0, 50, "apprentice", "ice" }, { "charge", 20, 0, 50, "apprentice", "lightning" },
                { "lightning_hammer", 100, 25, 300, "master", "lightning" },
                { "lightning_web", 15, 15, 70, "master", "lightning" },
                { "summon_storm_elemental", 100, 20, 400, "master", "lightning" },
                { "plague_of_darkness", 75, 15, 200, "master", "necromancy" },
                { "summon_skeleton_legion", 100, 20, 400, "master", "necromancy" },
                { "summon_shadow_wraith", 100, 20, 400, "master", "necromancy" },
                { "forests_curse", 75, 15, 200, "master", "earth" }, { "flight", 10, 0, 0, "master", "earth" },
                { "silverfish_swarm", 80, 20, 300, "master", "earth" },
                { "earthquake", 75, 25, 250, "master", "earth" }, { "black_hole", 150, 25, 400, "master", "sorcery" },
                { "shockwave", 65, 20, 150, "master", "sorcery" },
                { "summon_iron_golem", 175, 20, 400, "master", "sorcery" },
                { "arrow_rain", 75, 20, 300, "master", "sorcery" },
                { "diamondflesh", 100, 25, 300, "master", "healing" },
                { "font_of_vitality", 75, 20, 300, "master", "healing" },
                { "font_of_mana", 100, 15, 250, "master", "healing" }, { "mine", 5, 0, 5, "novice", "earth" },
                { "conjure_block", 10, 0, 10, "novice", "sorcery" }, { "muffle", 5, 0, 25, "novice", "sorcery" },
                { "ward", 5, 0, 30, "novice", "healing" }, { "evade", 5, 0, 5, "novice", "healing" },
                { "iceball", 10, 0, 15, "apprentice", "ice" },
                { "blinding_flash", 20, 0, 60, "apprentice", "lightning" },
                { "reversal", 40, 0, 80, "apprentice", "necromancy" },
                { "enrage", 20, 0, 100, "apprentice", "necromancy" },
                { "divination", 35, 0, 80, "apprentice", "sorcery" },
                { "empowering_presence", 30, 20, 60, "apprentice", "healing" },
                { "mark_sacrifice", 25, 0, 60, "apprentice", "healing" } });
    }

    @BeforeClass
    public static void load() {
        ClassLoader loader = RemainingSpellBatchTest.class.getClassLoader();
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
        String[] events = id.equals("flight") || id.equals("lightning_web")
            || id.equals("permafrost")
            || id.equals("ray_of_purification")
            || id.equals("greater_telekinesis") ? new String[] { ".start", ".loop", ".end" } : new String[] { "" };
        for (String event : events) {
            String key = "spell." + id + event;
            assertTrue(key, sounds.has(key));
            for (var sound : sounds.getAsJsonObject(key)
                .getAsJsonArray("sounds")) {
                String name = sound.isJsonPrimitive() ? sound.getAsString()
                    : sound.getAsJsonObject()
                        .get("name")
                        .getAsString();
                assertTrue("Sound asset must declare its Minecraft or mod namespace: " + name, name.contains(":"));
                if (name.startsWith("uraltezauber:")) assertNotNull(
                    name,
                    getClass().getClassLoader()
                        .getResource(
                            "assets/uraltezauber/sounds/" + name.substring("uraltezauber:".length()) + ".ogg"));
            }
        }
    }
}
