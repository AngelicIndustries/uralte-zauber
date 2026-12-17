package industries.angelic.uraltezauber.common.spell;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;

import net.minecraft.util.ResourceLocation;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellSnapshot;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyRegistry;

public class SpellDomainLoadingTest {

    private static final String SPELL = """
        {
          "schema": 2,
          "id": "%s",
          "behavior": "uraltezauber:summon_zombie",
          "action": "summon",
          "enabled": {
            "book": false,
            "scroll": false,
            "wands": false,
            "npcs": true,
            "dispensers": false,
            "commands": true,
            "treasure": false,
            "trades": false,
            "looting": false
          },
          "tier": "apprentice",
          "element": "necromancy",
          "type": "minion",
          "cost": 20,
          "chargeup": 0,
          "cooldown": 100,
          "base_properties": {
            "minion_lifetime": 600,
            "minion_count": 2,
            "summon_radius": 3
          }
        }
        """;

    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void loadsAnotherModsSpellsAfterItsOwn() throws Exception {
        File root = temporaryFolder.newFolder("resources");
        write(new File(root, "assets/othermod/spells/index.json"), """
            { "schema": 1, "spells": ["othermod:summon_thing"] }
            """);
        write(
            new File(root, "assets/othermod/spells/summon_thing.json"),
            String.format(SPELL, "othermod:summon_thing"));

        SpellSnapshot without = loader(root, Collections.emptyList()).load(temporaryFolder.newFolder("a"));
        SpellSnapshot with = loader(root, Collections.singletonList("othermod")).load(temporaryFolder.newFolder("b"));

        ResourceLocation id = new ResourceLocation("othermod", "summon_thing");
        Assert.assertNull(without.get(id));
        Assert.assertEquals(without.size() + 1, with.size());
        Assert.assertEquals(
            SpellElement.NECROMANCY,
            with.require(id)
                .getElement());
        Assert.assertEquals(
            20,
            with.require(id)
                .getManaCost());
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesAnIndexListingSpellsOfAnotherDomain() throws Exception {
        File root = temporaryFolder.newFolder("resources");
        write(new File(root, "assets/othermod/spells/index.json"), """
            { "schema": 1, "spells": ["uraltezauber:summon_thing"] }
            """);
        loader(root, Collections.singletonList("othermod")).load(temporaryFolder.newFolder("a"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesASpellUraltezauberAlreadyHas() throws Exception {
        File root = temporaryFolder.newFolder("resources");
        write(new File(root, "assets/othermod/spells/index.json"), """
            { "schema": 1, "spells": ["othermod:summon_zombie"] }
            """);
        write(
            new File(root, "assets/othermod/spells/summon_zombie.json"),
            String.format(SPELL, "uraltezauber:summon_zombie"));
        loader(root, Collections.singletonList("othermod")).load(temporaryFolder.newFolder("a"));
    }

    private static SpellDataLoader loader(File root, java.util.List<String> domains) throws Exception {
        SpellPropertyRegistry registry = BuiltInSpellProperties.createRegistry();
        registry.freeze();
        ClassLoader classLoader = new URLClassLoader(
            new URL[] { root.toURI()
                .toURL() },
            SpellDomainLoadingTest.class.getClassLoader());
        return new SpellDataLoader(classLoader, registry, modId -> false, domains);
    }

    private static void write(File file, String value) throws Exception {
        file.getParentFile()
            .mkdirs();
        Files.write(file.toPath(), value.getBytes(StandardCharsets.UTF_8));
    }
}
