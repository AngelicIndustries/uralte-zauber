package industries.angelic.uraltezauber.common.spell;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.util.ResourceLocation;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import industries.angelic.uraltezauber.api.spell.ChannelDefinition;
import industries.angelic.uraltezauber.api.spell.SpellAvailability;
import industries.angelic.uraltezauber.api.spell.SpellCastingAction;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.SpellType;
import industries.angelic.uraltezauber.api.spell.property.SpellProperties;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyCodecs;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyKey;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyRegistry;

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
        Arrays.asList(
            "weakest_mana",
            "minimum_flux",
            "grows",
            "reach",
            "area",
            "impact_area",
            "sustained",
            "backfire",
            "misfires")),
        GROWTH_KEYS = new HashSet<>(Arrays.asList("per_doubling", "cap", "status", "shown", "eased")),
        MISFIRE_KEYS = new HashSet<>(Arrays.asList("instability", "fizzle", "backfire", "surge", "share")),
        SUSTAINED_KEYS = new HashSet<>(Arrays.asList("upkeep_share", "flat_upkeep", "lasts"));

    private static ChannelDefinition parseChannel(JsonObject object, SpellProperties properties) {
        try {
            rejectUnknownKeys(object, CHANNEL_KEYS, "channel");
            ChannelDefinition.Builder builder = ChannelDefinition.builder(requireNumber(object, "weakest_mana"));
            if (object.has("minimum_flux")) builder.minimumFlux(requireNumber(object, "minimum_flux"));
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
                            !growth.has("shown") || requireBoolean(growth, "shown"),
                            growth.has("eased") && requireBoolean(growth, "eased")));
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
            if (object.has("impact_area")) {
                ResourceLocation id = SpellIds.parse(requireString(object, "impact_area"));
                if (!properties.containsId(id))
                    throw new IllegalArgumentException("impact_area names no base property");
                builder.impactArea(id);
            }
            if (object.has("sustained")) {
                JsonObject sustained = requireObject(object, "sustained");
                rejectUnknownKeys(sustained, SUSTAINED_KEYS, "channel.sustained");
                List<ResourceLocation> lasts = new ArrayList<>();
                if (sustained.has("lasts")) {
                    if (!sustained.get("lasts")
                        .isJsonArray()) throw new IllegalArgumentException("sustained.lasts must be an array");
                    for (JsonElement entry : sustained.getAsJsonArray("lasts")) {
                        ResourceLocation id = SpellIds.parse(entry.getAsString());
                        SpellPropertyKey<?> key = properties.key(id);
                        if (key == null || key.getValueType() != Integer.class)
                            throw new IllegalArgumentException("sustained.lasts " + id + ", not a whole base property");
                        lasts.add(id);
                    }
                }
                builder.sustained(optionalNumber(sustained, "upkeep_share"), lasts);
                if (sustained.has("flat_upkeep")) {
                    if (!sustained.get("flat_upkeep")
                        .isJsonPrimitive()
                        || !sustained.getAsJsonPrimitive("flat_upkeep")
                            .isBoolean())
                        throw new IllegalArgumentException("sustained.flat_upkeep must be true or false");
                    builder.flatUpkeep(
                        sustained.get("flat_upkeep")
                            .getAsBoolean());
                }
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
