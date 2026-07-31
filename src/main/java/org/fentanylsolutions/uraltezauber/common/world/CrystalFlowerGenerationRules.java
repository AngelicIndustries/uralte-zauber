package org.fentanylsolutions.uraltezauber.common.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.config.WorldgenConfig;

final class CrystalFlowerGenerationRules {

    private static String[] cachedEntries;
    private static ParsedRules cachedRules = new ParsedRules(Collections.emptyList());

    static Settings resolve(int dimensionId, BiomeGenBase biome) {
        if (!isDimensionEnabled(dimensionId)) {
            return null;
        }
        return currentRules().resolve(dimensionId, biome, defaults());
    }

    static boolean allowsFlowers(int dimensionId, BiomeGenBase biome) {
        Settings settings = resolve(dimensionId, biome);
        return settings != null && settings.patches > 0 && settings.attempts > 0;
    }

    static int maximumPatches(int dimensionId) {
        return currentRules().maximumPatches(dimensionId, defaults());
    }

    static int maximumAttempts(int dimensionId) {
        return currentRules().maximumAttempts(dimensionId, defaults());
    }

    static boolean isDimensionEnabled(int dimensionId) {
        int[] dimensions = WorldgenConfig.crystalFlowerDimensions;
        if (dimensions == null) {
            return false;
        }
        for (int configuredDimension : dimensions) {
            if (configuredDimension == dimensionId) {
                return true;
            }
        }
        return false;
    }

    static ParsedRules parse(String[] entries, Consumer<String> warningConsumer) {
        List<Rule> rules = new ArrayList<>();
        if (entries == null) {
            return new ParsedRules(rules);
        }
        for (int index = 0; index < entries.length; index++) {
            String entry = entries[index];
            if (entry == null || entry.trim()
                .isEmpty()) {
                continue;
            }
            try {
                rules.add(parseRule(entry));
            } catch (IllegalArgumentException exception) {
                warningConsumer.accept(
                    "Ignoring crystal flower biome override #" + (index + 1)
                        + " ('"
                        + entry
                        + "'): "
                        + exception.getMessage());
            }
        }
        return new ParsedRules(rules);
    }

    private static synchronized ParsedRules currentRules() {
        String[] entries = WorldgenConfig.crystalFlowerBiomeOverrides;
        if (!Arrays.equals(cachedEntries, entries)) {
            cachedEntries = entries == null ? null : entries.clone();
            cachedRules = parse(entries, message -> UralteZauber.LOG.warn(message));
        }
        return cachedRules;
    }

    private static Settings defaults() {
        return Settings.normalized(
            WorldgenConfig.crystalFlowerPatchesPerChunk,
            WorldgenConfig.crystalFlowerAttemptsPerPatch,
            WorldgenConfig.crystalFlowerMinimumY,
            WorldgenConfig.crystalFlowerMaximumY);
    }

    private static Rule parseRule(String entry) {
        Integer dimension = null;
        Selector selector = null;
        Integer patches = null;
        Integer attempts = null;
        Integer minimumY = null;
        Integer maximumY = null;

        for (String rawPart : entry.split(";")) {
            String part = rawPart.trim();
            if (part.isEmpty()) {
                continue;
            }
            String[] keyValue = part.split("=", 2);
            if (keyValue.length != 2 || keyValue[0].trim()
                .isEmpty()
                || keyValue[1].trim()
                    .isEmpty()) {
                throw new IllegalArgumentException("expected key=value fields separated by semicolons");
            }
            String key = keyValue[0].trim()
                .toLowerCase(Locale.ROOT);
            String value = keyValue[1].trim();
            switch (key) {
                case "dim", "dimension" -> dimension = parseInteger(value, "dimension");
                case "biome" -> selector = Selector.parse(value);
                case "patches" -> patches = parseBoundedInteger(value, "patches", 0, 128);
                case "attempts" -> attempts = parseBoundedInteger(value, "attempts", 0, 256);
                case "miny" -> minimumY = parseBoundedInteger(value, "minY", 0, 255);
                case "maxy" -> maximumY = parseBoundedInteger(value, "maxY", 1, 256);
                default -> throw new IllegalArgumentException("unknown field '" + keyValue[0].trim() + "'");
            }
        }

        if (dimension == null) {
            throw new IllegalArgumentException("missing dim");
        }
        if (selector == null) {
            throw new IllegalArgumentException("missing biome");
        }
        if (minimumY != null && maximumY != null && maximumY <= minimumY) {
            throw new IllegalArgumentException("maxY must be greater than minY");
        }
        return new Rule(dimension, selector, patches, attempts, minimumY, maximumY);
    }

    private static int parseBoundedInteger(String value, String field, int minimum, int maximum) {
        int parsed = parseInteger(value, field);
        if (parsed < minimum || parsed > maximum) {
            throw new IllegalArgumentException(field + " must be between " + minimum + " and " + maximum);
        }
        return parsed;
    }

    private static int parseInteger(String value, String field) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(field + " must be an integer");
        }
    }

    static final class Settings {

        final int patches;
        final int attempts;
        final int minimumY;
        final int maximumY;

        private Settings(int patches, int attempts, int minimumY, int maximumY) {
            this.patches = patches;
            this.attempts = attempts;
            this.minimumY = minimumY;
            this.maximumY = maximumY;
        }

        static Settings normalized(int patches, int attempts, int minimumY, int maximumY) {
            int normalizedMinimum = Math.max(0, Math.min(255, minimumY));
            int normalizedMaximum = Math.max(normalizedMinimum + 1, Math.min(256, maximumY));
            return new Settings(
                Math.max(0, Math.min(128, patches)),
                Math.max(0, Math.min(256, attempts)),
                normalizedMinimum,
                normalizedMaximum);
        }
    }

    static final class ParsedRules {

        private final List<Rule> rules;

        private ParsedRules(List<Rule> rules) {
            this.rules = Collections.unmodifiableList(new ArrayList<>(rules));
        }

        Settings resolve(int dimensionId, BiomeGenBase biome, Settings defaults) {
            Rule selected = null;
            for (Rule rule : rules) {
                if (rule.dimensionId == dimensionId && rule.selector.matches(biome)
                    && (selected == null || rule.selector.specificity >= selected.selector.specificity)) {
                    selected = rule;
                }
            }
            if (selected == null) {
                return defaults;
            }
            return Settings.normalized(
                selected.patches == null ? defaults.patches : selected.patches,
                selected.attempts == null ? defaults.attempts : selected.attempts,
                selected.minimumY == null ? defaults.minimumY : selected.minimumY,
                selected.maximumY == null ? defaults.maximumY : selected.maximumY);
        }

        int maximumPatches(int dimensionId, Settings defaults) {
            int maximum = defaults.patches;
            for (Rule rule : rules) {
                if (rule.dimensionId == dimensionId) {
                    maximum = Math.max(maximum, rule.patches == null ? defaults.patches : rule.patches);
                }
            }
            return maximum;
        }

        int maximumAttempts(int dimensionId, Settings defaults) {
            int maximum = defaults.attempts;
            for (Rule rule : rules) {
                if (rule.dimensionId == dimensionId) {
                    maximum = Math.max(maximum, rule.attempts == null ? defaults.attempts : rule.attempts);
                }
            }
            return maximum;
        }
    }

    private static final class Rule {

        private final int dimensionId;
        private final Selector selector;
        private final Integer patches;
        private final Integer attempts;
        private final Integer minimumY;
        private final Integer maximumY;

        private Rule(int dimensionId, Selector selector, Integer patches, Integer attempts, Integer minimumY,
            Integer maximumY) {
            this.dimensionId = dimensionId;
            this.selector = selector;
            this.patches = patches;
            this.attempts = attempts;
            this.minimumY = minimumY;
            this.maximumY = maximumY;
        }
    }

    private static final class Selector {

        private static final int ALL_SPECIFICITY = 0;
        private static final int TYPE_SPECIFICITY = 1;
        private static final int NAME_SPECIFICITY = 2;
        private static final int ID_SPECIFICITY = 3;

        private final Integer biomeId;
        private final String biomeName;
        private final BiomeDictionary.Type biomeType;
        private final int specificity;

        private Selector(Integer biomeId, String biomeName, BiomeDictionary.Type biomeType, int specificity) {
            this.biomeId = biomeId;
            this.biomeName = biomeName;
            this.biomeType = biomeType;
            this.specificity = specificity;
        }

        static Selector parse(String value) {
            if ("*".equals(value)) {
                return new Selector(null, null, null, ALL_SPECIFICITY);
            }
            if (startsWithIgnoreCase(value, "id:")) {
                return byId(
                    value.substring(3)
                        .trim());
            }
            if (startsWithIgnoreCase(value, "name:")) {
                return byName(
                    value.substring(5)
                        .trim());
            }
            if (startsWithIgnoreCase(value, "type:")) {
                return byType(
                    value.substring(5)
                        .trim());
            }
            if (value.matches("[+-]?\\d+")) {
                return byId(value);
            }
            return byName(value);
        }

        private static Selector byId(String value) {
            int biomeId = parseInteger(value, "biome ID");
            if (biomeId < 0 || biomeId >= BiomeGenBase.getBiomeGenArray().length) {
                throw new IllegalArgumentException(
                    "biome ID must be between 0 and " + (BiomeGenBase.getBiomeGenArray().length - 1));
            }
            return new Selector(biomeId, null, null, ID_SPECIFICITY);
        }

        private static Selector byName(String value) {
            String normalized = normalizeName(value);
            if (normalized.isEmpty()) {
                throw new IllegalArgumentException("biome name may not be empty");
            }
            return new Selector(null, normalized, null, NAME_SPECIFICITY);
        }

        private static Selector byType(String value) {
            for (BiomeDictionary.Type type : BiomeDictionary.Type.values()) {
                if (type.name()
                    .equalsIgnoreCase(value)) {
                    return new Selector(null, null, type, TYPE_SPECIFICITY);
                }
            }
            throw new IllegalArgumentException("unknown biome dictionary type '" + value + "'");
        }

        boolean matches(BiomeGenBase biome) {
            if (biome == null) {
                return false;
            }
            if (specificity == ALL_SPECIFICITY) {
                return true;
            }
            if (biomeId != null) {
                return biome.biomeID == biomeId;
            }
            if (biomeName != null) {
                return biomeName.equals(normalizeName(biome.biomeName));
            }
            return BiomeDictionary.isBiomeOfType(biome, biomeType);
        }

        private static boolean startsWithIgnoreCase(String value, String prefix) {
            return value.regionMatches(true, 0, prefix, 0, prefix.length());
        }

        private static String normalizeName(String name) {
            StringBuilder normalized = new StringBuilder();
            for (int index = 0; index < name.length(); index++) {
                char character = name.charAt(index);
                if (Character.isLetterOrDigit(character)) {
                    normalized.append(Character.toLowerCase(character));
                }
            }
            return normalized.toString();
        }
    }

    private CrystalFlowerGenerationRules() {}
}
