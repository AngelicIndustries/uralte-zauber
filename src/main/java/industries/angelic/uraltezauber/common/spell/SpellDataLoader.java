package industries.angelic.uraltezauber.common.spell;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.util.ResourceLocation;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellSnapshot;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyRegistry;

public final class SpellDataLoader {

    public static final String INDEX_RESOURCE = "assets/" + UralteZauber.MODID + "/spells/index.json";

    private static final Set<String> INDEX_KEYS = new HashSet<>(Arrays.asList("schema", "spells"));
    private static final Set<String> OVERRIDE_KEYS = new HashSet<>(
        Arrays.asList("enabled", "cost", "chargeup", "cooldown", "base_properties", "channel"));

    private final ClassLoader classLoader;
    private final SpellDefinitionParser parser;
    private final Predicate<String> modLoaded;
    private final Collection<String> extraDomains;

    /** Loads only the spells that need no other mod, as outside a running game. */
    public SpellDataLoader(ClassLoader classLoader, SpellPropertyRegistry propertyRegistry) {
        this(classLoader, propertyRegistry, modId -> false);
    }

    /** {@code modLoaded} decides whether a spell's {@code "requires"} mods are present. */
    public SpellDataLoader(ClassLoader classLoader, SpellPropertyRegistry propertyRegistry,
        Predicate<String> modLoaded) {
        this(classLoader, propertyRegistry, modLoaded, Collections.<String>emptyList());
    }

    /**
     * {@code extraDomains} are other mods' resource domains whose {@code assets/<domain>/spells/index.json} lists
     * spells of their own, in that domain, after Uralte Zauber's.
     */
    public SpellDataLoader(ClassLoader classLoader, SpellPropertyRegistry propertyRegistry, Predicate<String> modLoaded,
        Collection<String> extraDomains) {
        this.classLoader = classLoader;
        this.parser = new SpellDefinitionParser(propertyRegistry);
        this.modLoaded = modLoaded;
        this.extraDomains = new ArrayList<>(extraDomains);
    }

    public SpellSnapshot load(File overrideDirectory) {
        List<ResourceLocation> index = loadIndex();
        Map<ResourceLocation, JsonObject> overrides = loadOverrides(overrideDirectory, index);
        List<SpellDefinition> definitions = new ArrayList<>();
        for (ResourceLocation id : index) {
            JsonObject base = loadDefinitionResource(id);
            // A spell for another mod doesn't exist without it; its overrides simply go unused
            if (!requiredModsLoaded(base, resourcePath(id))) continue;
            JsonObject override = overrides.get(id);
            JsonObject effective = override == null ? base : merge(base, override);
            SpellDefinition definition = parser.parse(effective, resourcePath(id));
            if (!id.equals(definition.getId())) {
                throw new IllegalArgumentException(
                    "Spell index ID " + id + " does not match definition ID " + definition.getId());
            }
            definitions.add(definition);
        }
        return SpellSnapshot.create(definitions);
    }

    private List<ResourceLocation> loadIndex() {
        List<ResourceLocation> result = new ArrayList<>();
        Set<ResourceLocation> seen = new HashSet<>();
        readIndex(INDEX_RESOURCE, null, result, seen);
        for (String domain : extraDomains) readIndex("assets/" + domain + "/spells/index.json", domain, result, seen);
        return result;
    }

    /** Adds an index's spells to {@code result}; another mod's index may only list spells in its own domain. */
    private void readIndex(String resource, String domain, List<ResourceLocation> result, Set<ResourceLocation> seen) {
        JsonObject root = readResource(resource);
        rejectUnknownKeys(root, INDEX_KEYS, "spell index");
        int schema = requireInteger(root, "schema");
        if (schema != 1) {
            throw new IllegalArgumentException("Unsupported spell index schema: " + schema);
        }
        JsonElement spellsElement = require(root, "spells");
        if (!spellsElement.isJsonArray()) {
            throw new IllegalArgumentException("Spell index 'spells' must be an array");
        }

        JsonArray spells = spellsElement.getAsJsonArray();
        for (JsonElement element : spells) {
            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive()
                .isString()) {
                throw new IllegalArgumentException("Spell index entries must be strings");
            }
            ResourceLocation id = SpellIds.parse(element.getAsString());
            if (domain != null && !domain.equals(id.getResourceDomain())) {
                throw new IllegalArgumentException("Spell index " + resource + " lists " + id + " outside " + domain);
            }
            if (!seen.add(id)) {
                throw new IllegalArgumentException("Duplicate spell index ID: " + id);
            }
            result.add(id);
        }
    }

    private JsonObject loadDefinitionResource(ResourceLocation id) {
        return readResource(resourcePath(id));
    }

    private Map<ResourceLocation, JsonObject> loadOverrides(File directory, Collection<ResourceLocation> knownIds) {
        if (!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory()) {
            throw new IllegalStateException("Unable to create spell override directory: " + directory);
        }
        Set<ResourceLocation> known = new HashSet<>(knownIds);
        Map<ResourceLocation, JsonObject> result = new HashMap<>();
        for (File file : listJsonFiles(directory)) {
            String relativePath = directory.toPath()
                .relativize(file.toPath())
                .toString()
                .replace(File.separatorChar, '/');
            ResourceLocation id = SpellIds
                .parse(UralteZauber.MODID + ":" + relativePath.substring(0, relativePath.length() - ".json".length()));
            if (!known.contains(id)) {
                throw new IllegalArgumentException("Override targets unknown spell ID: " + id);
            }
            JsonObject override = readFile(file);
            rejectUnknownKeys(override, OVERRIDE_KEYS, "spell override " + id);
            rejectNulls(override, "spell override " + id);
            JsonObject previous = result.putIfAbsent(id, override);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate spell override: " + id);
            }
        }
        return result;
    }

    private JsonObject readResource(String path) {
        InputStream stream = classLoader.getResourceAsStream(path);
        if (stream == null) {
            throw new IllegalArgumentException("Missing spell resource: " + path);
        }
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return parseObject(reader, path);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read spell resource: " + path, exception);
        }
    }

    private static JsonObject readFile(File file) {
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            return parseObject(reader, file.toString());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read spell override: " + file, exception);
        }
    }

    private static JsonObject parseObject(Reader reader, String source) {
        JsonElement parsed;
        try {
            parsed = new JsonParser().parse(reader);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Malformed JSON in " + source, exception);
        }
        if (!parsed.isJsonObject()) {
            throw new IllegalArgumentException("Expected a JSON object in " + source);
        }
        return parsed.getAsJsonObject();
    }

    private static List<File> listJsonFiles(File directory) {
        List<File> result = new ArrayList<>();
        collectJsonFiles(directory, result);
        result.sort(Comparator.comparing(File::getPath));
        return result;
    }

    private static void collectJsonFiles(File directory, List<File> result) {
        File[] children = directory.listFiles();
        if (children == null) {
            throw new IllegalStateException("Unable to list spell override directory: " + directory);
        }
        Arrays.sort(children, Comparator.comparing(File::getName));
        for (File child : children) {
            if (child.isDirectory()) {
                collectJsonFiles(child, result);
            } else if (child.isFile() && child.getName()
                .endsWith(".json")) {
                    result.add(child);
                }
        }
    }

    private boolean requiredModsLoaded(JsonObject definition, String source) {
        JsonElement requires = definition.get("requires");
        if (requires == null) return true;
        if (!requires.isJsonArray()) throw new IllegalArgumentException(source + ": 'requires' must be an array");
        for (JsonElement mod : requires.getAsJsonArray()) {
            if (!mod.isJsonPrimitive() || !mod.getAsJsonPrimitive()
                .isString()) throw new IllegalArgumentException(source + ": 'requires' entries must be mod IDs");
            if (!modLoaded.test(mod.getAsString())) return false;
        }
        return true;
    }

    private static JsonObject merge(JsonObject base, JsonObject override) {
        JsonObject result = parseObject(base.toString());
        mergeInto(result, override);
        return result;
    }

    private static JsonObject parseObject(String json) {
        return new JsonParser().parse(json)
            .getAsJsonObject();
    }

    private static void mergeInto(JsonObject destination, JsonObject override) {
        for (Map.Entry<String, JsonElement> entry : override.entrySet()) {
            JsonElement existing = destination.get(entry.getKey());
            JsonElement replacement = entry.getValue();
            if (existing != null && existing.isJsonObject() && replacement.isJsonObject()) {
                mergeInto(existing.getAsJsonObject(), replacement.getAsJsonObject());
            } else {
                destination.add(entry.getKey(), replacement);
            }
        }
    }

    private static void rejectNulls(JsonElement element, String source) {
        if (element.isJsonNull()) {
            throw new IllegalArgumentException(source + " must not contain null values");
        }
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject()
                .entrySet()) {
                rejectNulls(entry.getValue(), source + "." + entry.getKey());
            }
        } else if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                rejectNulls(child, source);
            }
        }
    }

    private static void rejectUnknownKeys(JsonObject object, Set<String> allowed, String section) {
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            if (!allowed.contains(entry.getKey())) {
                throw new IllegalArgumentException("Unknown " + section + " key: " + entry.getKey());
            }
        }
    }

    private static JsonElement require(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) {
            throw new IllegalArgumentException("Missing required key: " + key);
        }
        return value;
    }

    private static int requireInteger(JsonObject object, String key) {
        return industries.angelic.uraltezauber.api.spell.property.SpellPropertyCodecs.INTEGER
            .read(require(object, key));
    }

    private static String resourcePath(ResourceLocation id) {
        return "assets/" + id.getResourceDomain() + "/spells/" + id.getResourcePath() + ".json";
    }
}
