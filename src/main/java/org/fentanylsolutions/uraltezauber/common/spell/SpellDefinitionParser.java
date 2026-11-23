package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.ChannelDefinition;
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
            // How it is channelled from its caster's reserve; without it, it is cast from wand mana
            "channel",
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
            ChannelDefinition channel = root.has("channel") ? parseChannel(requireObject(root, "channel"), properties)
                : null;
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
                properties,
                channel);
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

    private static final Set<String> CHANNEL_KEYS = new HashSet<>(
        Arrays.asList("weakest_mana", "grows", "reach", "area", "backfire", "misfires")),
        GROWTH_KEYS = new HashSet<>(Arrays.asList("per_doubling", "cap", "status", "shown")),
        MISFIRE_KEYS = new HashSet<>(Arrays.asList("instability", "fizzle", "backfire", "surge", "share"));

    private static ChannelDefinition parseChannel(JsonObject object, SpellProperties properties) {
        try {
            rejectUnknownKeys(object, CHANNEL_KEYS, "channel");
            ChannelDefinition.Builder builder = ChannelDefinition.builder(requireNumber(object, "weakest_mana"));
            if (object.has("grows")) {
                for (Map.Entry<String, JsonElement> entry : requireObject(object, "grows").entrySet()) {
                    ResourceLocation id = SpellIds.parse(entry.getKey());
                    SpellPropertyKey<?> key = properties.key(id);
                    if (key == null)
                        throw new IllegalArgumentException("grows " + entry.getKey() + ", not a base property");
                    if (key.getValueType() != Double.class && key.getValueType() != Integer.class) {
                        throw new IllegalArgumentException("grows " + entry.getKey() + ", which is not a number");
                    }
                    if (!entry.getValue()
                        .isJsonObject())
                        throw new IllegalArgumentException("grows." + entry.getKey() + " must be an object");
                    JsonObject growth = entry.getValue()
                        .getAsJsonObject();
                    rejectUnknownKeys(growth, GROWTH_KEYS, "grows." + entry.getKey());
                    builder.grow(
                        new ChannelDefinition.Growth(
                            id,
                            optionalNumber(growth, "per_doubling"),
                            optionalNumber(growth, "cap"),
                            growth.has("status") ? requireString(growth, "status") : null,
                            !growth.has("shown") || requireBoolean(growth, "shown")));
                }
            }
            if (object.has("reach")) {
                JsonElement reach = object.get("reach");
                if (reach.isJsonPrimitive() && reach.getAsJsonPrimitive()
                    .isNumber()) builder.reach(reach.getAsDouble());
                else {
                    ResourceLocation id = SpellIds.parse(requireString(object, "reach"));
                    if (!properties.containsId(id)) throw new IllegalArgumentException("reach names no base property");
                    builder.reach(id);
                }
            }
            if (object.has("area")) {
                ResourceLocation id = SpellIds.parse(requireString(object, "area"));
                if (!properties.containsId(id)) throw new IllegalArgumentException("area names no base property");
                builder.area(id);
            }
            if (object.has("backfire")) builder.backfire(parseBackfire(requireObject(object, "backfire")));
            if (object.has("misfires")) {
                JsonObject misfires = requireObject(object, "misfires");
                rejectUnknownKeys(misfires, MISFIRE_KEYS, "channel.misfires");
                builder.misfires(
                    optionalNumber(misfires, "instability"),
                    optionalNumber(misfires, "fizzle"),
                    optionalNumber(misfires, "backfire"),
                    optionalNumber(misfires, "surge"),
                    optionalNumber(misfires, "share"));
            }
            return builder.build();
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Invalid channel: " + exception.getMessage(), exception);
        }
    }

    private static ChannelDefinition.Backfire parseBackfire(JsonObject object) {
        String kind = requireString(object, "kind");
        Map<String, Object> parameters = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            if ("kind".equals(entry.getKey())) continue;
            JsonElement value = entry.getValue();
            if (!value.isJsonPrimitive())
                throw new IllegalArgumentException("backfire." + entry.getKey() + " must be a number or a string");
            parameters.put(
                entry.getKey(),
                value.getAsJsonPrimitive()
                    .isNumber() ? (Object) value.getAsDouble() : value.getAsString());
        }
        return new ChannelDefinition.Backfire(kind, parameters);
    }

    private static boolean requireBoolean(JsonObject object, String key) {
        JsonElement value = require(object, key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive()
            .isBoolean()) {
            throw new IllegalArgumentException(key + " must be true or false");
        }
        return value.getAsBoolean();
    }

    private static double requireNumber(JsonObject object, String key) {
        JsonElement value = require(object, key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive()
            .isNumber()) {
            throw new IllegalArgumentException(key + " must be a number");
        }
        return value.getAsDouble();
    }

    private static Double optionalNumber(JsonObject object, String key) {
        return object.has(key) ? requireNumber(object, key) : null;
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
