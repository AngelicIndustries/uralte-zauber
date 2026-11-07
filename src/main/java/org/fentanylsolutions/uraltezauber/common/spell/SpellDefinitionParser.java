package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellCastingAction;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyCodecs;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyKey;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyRegistry;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class SpellDefinitionParser {

    private static final Set<String> TOP_LEVEL_KEYS = new HashSet<>(
        Arrays.asList(
            "schema",
            "id",
            "behavior",
            "action",
            "enabled",
            "tier",
            "element",
            "type",
            "cost",
            "chargeup",
            "cooldown",
            "base_properties",
            // Mods the spell needs; the loader leaves the spell out without them
            "requires"));

    private final SpellPropertyRegistry propertyRegistry;

    public SpellDefinitionParser(SpellPropertyRegistry propertyRegistry) {
        this.propertyRegistry = propertyRegistry;
    }

    public SpellDefinition parse(JsonObject root, String source) {
        try {
            rejectUnknownKeys(root, TOP_LEVEL_KEYS, "definition");
            int schema = requireInteger(root, "schema");
            if (schema != 2) {
                throw new IllegalArgumentException("Unsupported schema: " + schema);
            }
            ResourceLocation id = SpellIds.parse(requireString(root, "id"));
            ResourceLocation behaviorId = SpellIds.parse(requireString(root, "behavior"));
            SpellCastingAction castingAction = SpellCastingAction.fromSerializedName(requireString(root, "action"));
            Map<SpellAvailability, Boolean> availability = parseAvailability(requireObject(root, "enabled"));
            SpellTier tier = SpellTier.fromSerializedName(requireString(root, "tier"));
            SpellElement element = SpellElement.fromSerializedName(requireString(root, "element"));
            SpellType type = SpellType.fromSerializedName(requireString(root, "type"));
            int manaCost = requireNonNegativeInteger(root, "cost");
            int chargeUpTicks = requireNonNegativeInteger(root, "chargeup");
            int cooldownTicks = requireNonNegativeInteger(root, "cooldown");
            SpellProperties properties = parseProperties(requireObject(root, "base_properties"));
            return new SpellDefinition(
                id,
                behaviorId,
                castingAction,
                availability,
                tier,
                element,
                type,
                manaCost,
                chargeUpTicks,
                cooldownTicks,
                properties);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(
                "Invalid spell definition " + source + ": " + exception.getMessage(),
                exception);
        }
    }

    private Map<SpellAvailability, Boolean> parseAvailability(JsonObject object) {
        Set<String> allowed = new HashSet<>();
        for (SpellAvailability availability : SpellAvailability.values()) {
            allowed.add(availability.getSerializedName());
        }
        rejectUnknownKeys(object, allowed, "enabled");
        EnumMap<SpellAvailability, Boolean> result = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability availability : SpellAvailability.values()) {
            JsonElement value = require(object, availability.getSerializedName());
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive()
                .isBoolean()) {
                throw new IllegalArgumentException(
                    "enabled." + availability.getSerializedName() + " must be a boolean");
            }
            result.put(availability, value.getAsBoolean());
        }
        return result;
    }

    private SpellProperties parseProperties(JsonObject object) {
        SpellProperties.Builder builder = SpellProperties.builder();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            ResourceLocation id = SpellIds.parse(entry.getKey());
            putDecoded(builder, propertyRegistry.require(id), entry.getValue(), entry.getKey());
        }
        return builder.build();
    }

    private static <T> void putDecoded(SpellProperties.Builder builder, SpellPropertyKey<T> key, JsonElement element,
        String serializedName) {
        try {
            builder.put(
                key,
                key.getCodec()
                    .read(element));
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(
                "Invalid base_properties." + serializedName + ": " + exception.getMessage(),
                exception);
        }
    }

    private static void rejectUnknownKeys(JsonObject object, Set<String> allowed, String section) {
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            String key = entry.getKey();
            if (!allowed.contains(key)) {
                throw new IllegalArgumentException("Unknown " + section + " key: " + key);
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

    private static JsonObject requireObject(JsonObject object, String key) {
        JsonElement value = require(object, key);
        if (!value.isJsonObject()) {
            throw new IllegalArgumentException(key + " must be an object");
        }
        return value.getAsJsonObject();
    }

    private static String requireString(JsonObject object, String key) {
        JsonElement value = require(object, key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive()
            .isString()) {
            throw new IllegalArgumentException(key + " must be a string");
        }
        return value.getAsString();
    }

    private static int requireNonNegativeInteger(JsonObject object, String key) {
        int value = requireInteger(object, key);
        if (value < 0) {
            throw new IllegalArgumentException(key + " must be non-negative");
        }
        return value;
    }

    private static int requireInteger(JsonObject object, String key) {
        return SpellPropertyCodecs.INTEGER.read(require(object, key));
    }
}
