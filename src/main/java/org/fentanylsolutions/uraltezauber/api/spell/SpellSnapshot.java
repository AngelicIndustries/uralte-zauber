package org.fentanylsolutions.uraltezauber.api.spell;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyKey;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class SpellSnapshot {

    private final Map<ResourceLocation, SpellDefinition> definitions;
    private final String canonicalJson;
    private final String hash;

    private SpellSnapshot(Map<ResourceLocation, SpellDefinition> definitions, String canonicalJson, String hash) {
        this.definitions = definitions;
        this.canonicalJson = canonicalJson;
        this.hash = hash;
    }

    public static SpellSnapshot create(Collection<SpellDefinition> definitions) {
        List<SpellDefinition> sorted = new ArrayList<>(definitions);
        sorted.sort(
            Comparator.comparing(
                definition -> definition.getId()
                    .toString()));

        Map<ResourceLocation, SpellDefinition> byId = new LinkedHashMap<>();
        JsonArray canonicalDefinitions = new JsonArray();
        for (SpellDefinition definition : sorted) {
            SpellDefinition previous = byId.putIfAbsent(definition.getId(), definition);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate spell ID: " + definition.getId());
            }
            canonicalDefinitions.add(toCanonicalJson(definition));
        }

        String canonicalJson = canonicalDefinitions.toString();
        return new SpellSnapshot(
            Collections.unmodifiableMap(byId),
            canonicalJson,
            sha256(canonicalJson.getBytes(StandardCharsets.UTF_8)));
    }

    public SpellDefinition get(ResourceLocation id) {
        return definitions.get(id);
    }

    public SpellDefinition require(ResourceLocation id) {
        SpellDefinition definition = get(id);
        if (definition == null) {
            throw new IllegalArgumentException("Unknown spell ID: " + id);
        }
        return definition;
    }

    public Collection<SpellDefinition> values() {
        return definitions.values();
    }

    public int size() {
        return definitions.size();
    }

    public String getCanonicalJson() {
        return canonicalJson;
    }

    public String getHash() {
        return hash;
    }

    private static JsonObject toCanonicalJson(SpellDefinition definition) {
        JsonObject root = new JsonObject();
        root.addProperty("schema", 2);
        root.addProperty(
            "id",
            definition.getId()
                .toString());
        root.addProperty(
            "behavior",
            definition.getBehaviorId()
                .toString());
        root.addProperty(
            "action",
            definition.getCastingAction()
                .getSerializedName());

        JsonObject enabled = new JsonObject();
        for (SpellAvailability availability : SpellAvailability.values()) {
            enabled.addProperty(availability.getSerializedName(), definition.isAvailableFrom(availability));
        }
        root.add("enabled", enabled);
        root.addProperty(
            "tier",
            definition.getTier()
                .getSerializedName());
        root.addProperty(
            "element",
            definition.getElement()
                .getSerializedName());
        root.addProperty(
            "type",
            definition.getType()
                .getSerializedName());
        root.addProperty("cost", definition.getManaCost());
        root.addProperty("chargeup", definition.getChargeUpTicks());
        root.addProperty("cooldown", definition.getCooldownTicks());

        JsonObject properties = new JsonObject();
        List<Map.Entry<SpellPropertyKey<?>, Object>> entries = new ArrayList<>(
            definition.getBaseProperties()
                .asMap()
                .entrySet());
        entries.sort(
            Comparator.comparing(
                entry -> entry.getKey()
                    .getId()
                    .toString()));
        for (Map.Entry<SpellPropertyKey<?>, Object> entry : entries) {
            properties.add(
                entry.getKey()
                    .getId()
                    .toString(),
                encode(entry.getKey(), entry.getValue()));
        }
        root.add("base_properties", properties);
        return root;
    }

    private static <T> JsonElement encode(SpellPropertyKey<T> key, Object value) {
        return key.getCodec()
            .write(
                key.getValueType()
                    .cast(value));
    }

    private static String sha256(byte[] value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(value);
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte element : digest) {
                result.append(String.format("%02x", element & 0xff));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
