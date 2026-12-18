package industries.angelic.uraltezauber.api.spell;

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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import industries.angelic.uraltezauber.api.spell.property.SpellPropertyKey;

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
        if (definition.getChannel() != null) root.add("channel", toCanonicalJson(definition.getChannel()));
        return root;
    }

    private static JsonObject toCanonicalJson(ChannelDefinition channel) {
        JsonObject root = new JsonObject();
        root.addProperty("weakest_mana", channel.getWeakestMana());
        if (channel.getMinimumFlux() != null) root.addProperty("minimum_flux", channel.getMinimumFlux());
        JsonObject grows = new JsonObject();
        for (ChannelDefinition.Growth growth : channel.getGrows()) {
            JsonObject entry = new JsonObject();
            if (growth.getPerDoubling() != null) entry.addProperty("per_doubling", growth.getPerDoubling());
            if (growth.getCap() != null) entry.addProperty("cap", growth.getCap());
            if (growth.getStatus() != null) entry.addProperty("status", growth.getStatus());
            if (!growth.isShown()) entry.addProperty("shown", false);
            grows.add(
                growth.getProperty()
                    .toString(),
                entry);
        }
        root.add("grows", grows);
        if (channel.getReach() != null) root.addProperty("reach", channel.getReach());
        if (channel.getReachProperty() != null) root.addProperty(
            "reach",
            channel.getReachProperty()
                .toString());
        if (channel.getAreaProperty() != null) root.addProperty(
            "area",
            channel.getAreaProperty()
                .toString());
        if (channel.getImpactAreaProperty() != null) root.addProperty(
            "impact_area",
            channel.getImpactAreaProperty()
                .toString());
        if (channel.isSustained()) {
            JsonObject sustained = new JsonObject();
            if (channel.getUpkeepShare() != null) sustained.addProperty("upkeep_share", channel.getUpkeepShare());
            if (channel.isUpkeepFlat()) sustained.addProperty("flat_upkeep", true);
            if (!channel.getLasts()
                .isEmpty()) {
                JsonArray lasts = new JsonArray();
                for (ResourceLocation id : channel.getLasts())
                    lasts.add(new com.google.gson.JsonPrimitive(id.toString()));
                sustained.add("lasts", lasts);
            }
            root.add("sustained", sustained);
        }
        if (channel.getBackfire() != null) {
            JsonObject backfire = new JsonObject();
            backfire.addProperty(
                "kind",
                channel.getBackfire()
                    .getKind());
            new java.util.TreeMap<>(
                channel.getBackfire()
                    .getParameters()).forEach((key, value) -> {
                        if (value instanceof Double number) backfire.addProperty(key, number);
                        else backfire.addProperty(key, (String) value);
                    });
            root.add("backfire", backfire);
        }
        JsonObject misfires = new JsonObject();
        if (channel.getInstability() != null) misfires.addProperty("instability", channel.getInstability());
        if (channel.getFizzleWeight() != null) misfires.addProperty("fizzle", channel.getFizzleWeight());
        if (channel.getBackfireWeight() != null) misfires.addProperty("backfire", channel.getBackfireWeight());
        if (channel.getSurgeWeight() != null) misfires.addProperty("surge", channel.getSurgeWeight());
        if (channel.getBackfireShare() != null) misfires.addProperty("share", channel.getBackfireShare());
        root.add("misfires", misfires);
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
