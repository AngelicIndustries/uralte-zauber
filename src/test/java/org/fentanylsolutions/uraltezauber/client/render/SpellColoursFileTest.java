package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.fentanylsolutions.uraltezauber.common.magic.MagicElement;
import org.junit.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class SpellColoursFileTest {

    @Test
    public void everyElementHasACanonColourAndEverySpellEntryIsWellFormed() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream("/assets/uraltezauber/spell_colours.json")) {
            assertNotNull(stream);
            JsonObject root = new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8))
                .getAsJsonObject();
            JsonObject elements = root.getAsJsonObject("elements");
            for (MagicElement element : MagicElement.values()) assertTrue(
                element + " has a colour",
                elements.has(element.getSerializedName()) && hex(
                    elements.get(element.getSerializedName())
                        .getAsString()));
            for (Map.Entry<String, JsonElement> spell : root.getAsJsonObject("spells")
                .entrySet()) {
                JsonObject colours = spell.getValue()
                    .getAsJsonObject();
                assertTrue(
                    spell.getKey(),
                    hex(
                        colours.get("colour")
                            .getAsString())
                        && (!colours.has("glow") || hex(
                            colours.get("glow")
                                .getAsString())));
            }
        }
    }

    private static boolean hex(String value) {
        return value.matches("#[0-9a-fA-F]{6}");
    }
}
