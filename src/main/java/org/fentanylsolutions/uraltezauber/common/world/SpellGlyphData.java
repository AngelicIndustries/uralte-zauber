package org.fentanylsolutions.uraltezauber.common.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.regex.Pattern;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

/**
 * Persistent per-world aliases used to render undiscovered spells in the
 * Standard Galactic Alphabet without leaking their real names or descriptions.
 */
public final class SpellGlyphData extends WorldSavedData {

    public static final String NAME = UralteZauber.MODID + "_glyphs";
    public static final int DATA_VERSION = 1;
    static final int MAX_ENTRIES = 4096;
    static final int MAX_NAME_LENGTH = 64;
    static final int MAX_DESCRIPTION_LENGTH = 1024;

    private static final String VERSION_KEY = "version";
    private static final String ENTRIES_KEY = "entries";
    private static final String ID_KEY = "id";
    private static final String NAME_KEY = "name";
    private static final String DESCRIPTION_KEY = "description";
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz";
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    private static volatile Map<ResourceLocation, Glyph> clientGlyphs = Collections.emptyMap();

    private final Map<ResourceLocation, Glyph> glyphs = new LinkedHashMap<>();

    public SpellGlyphData() {
        this(NAME);
    }

    public SpellGlyphData(String name) {
        super(name);
    }

    public static SpellGlyphData get(World world) {
        Objects.requireNonNull(world, "world");
        if (world.isRemote) {
            throw new IllegalArgumentException("Persistent glyph data is server-side only");
        }
        World storageWorld = canonicalStorageWorld(world);
        SpellGlyphData data = (SpellGlyphData) storageWorld.loadItemData(SpellGlyphData.class, NAME);
        if (data == null) {
            data = new SpellGlyphData();
            storageWorld.setItemData(NAME, data);
        }
        if (data.ensureDefinitions(SpellDataManager.current(), storageWorld.getSeed())) {
            data.markDirty();
        }
        return data;
    }

    public String getName(ResourceLocation spellId) {
        Glyph glyph = glyphs.get(spellId);
        return glyph == null ? "" : glyph.name();
    }

    public String getDescription(ResourceLocation spellId) {
        Glyph glyph = glyphs.get(spellId);
        return glyph == null ? "" : glyph.description();
    }

    public static String getClientName(ResourceLocation spellId) {
        Glyph glyph = clientGlyphs.get(spellId);
        return glyph == null ? unknownFallback(spellId) : glyph.name();
    }

    public static String getClientDescription(ResourceLocation spellId) {
        Glyph glyph = clientGlyphs.get(spellId);
        return glyph == null ? unknownFallback(spellId) : glyph.description();
    }

    public NBTTagCompound writeSyncData() {
        return writePayload(currentEntriesOnly());
    }

    public static void applyClientSync(NBTTagCompound payload) {
        clientGlyphs = Collections.unmodifiableMap(readPayload(payload, false));
    }

    public static void clearClientSync() {
        clientGlyphs = Collections.emptyMap();
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        glyphs.clear();
        glyphs.putAll(readPayload(compound, true));
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        NBTTagCompound payload = writePayload(glyphs);
        for (Object keyObject : payload.func_150296_c()) {
            String key = (String) keyObject;
            compound.setTag(key, payload.getTag(key));
        }
    }

    boolean ensureDefinitions(SpellSnapshot snapshot, long worldSeed) {
        boolean changed = false;
        List<SpellDefinition> definitions = new ArrayList<>(snapshot.values());
        definitions.sort(
            Comparator.comparing(
                definition -> definition.getId()
                    .toString()));
        for (SpellDefinition definition : definitions) {
            ResourceLocation spellId = definition.getId();
            if (WandData.EMPTY_SPELL.equals(spellId) || glyphs.containsKey(spellId)) {
                continue;
            }
            if (glyphs.size() >= MAX_ENTRIES) {
                UralteZauber.LOG.warn("Cannot generate more than {} persistent spell glyph entries", MAX_ENTRIES);
                break;
            }
            Random random = new Random(mixSeed(worldSeed, spellId.toString()));
            glyphs.put(spellId, new Glyph(generateName(random), generateDescription(random)));
            changed = true;
        }
        return changed;
    }

    private Map<ResourceLocation, Glyph> currentEntriesOnly() {
        Map<ResourceLocation, Glyph> result = new LinkedHashMap<>();
        List<SpellDefinition> definitions = new ArrayList<>(
            SpellDataManager.current()
                .values());
        definitions.sort(
            Comparator.comparing(
                definition -> definition.getId()
                    .toString()));
        for (SpellDefinition definition : definitions) {
            Glyph glyph = glyphs.get(definition.getId());
            if (glyph != null) {
                result.put(definition.getId(), glyph);
            }
        }
        return result;
    }

    private static NBTTagCompound writePayload(Map<ResourceLocation, Glyph> values) {
        NBTTagCompound compound = new NBTTagCompound();
        compound.setInteger(VERSION_KEY, DATA_VERSION);
        NBTTagList entries = new NBTTagList();
        List<Map.Entry<ResourceLocation, Glyph>> sorted = new ArrayList<>(values.entrySet());
        sorted.sort(
            Comparator.comparing(
                entry -> entry.getKey()
                    .toString()));
        for (Map.Entry<ResourceLocation, Glyph> entry : sorted) {
            if (entries.tagCount() >= MAX_ENTRIES) {
                break;
            }
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString(
                ID_KEY,
                entry.getKey()
                    .toString());
            tag.setString(
                NAME_KEY,
                entry.getValue()
                    .name());
            tag.setString(
                DESCRIPTION_KEY,
                entry.getValue()
                    .description());
            entries.appendTag(tag);
        }
        compound.setTag(ENTRIES_KEY, entries);
        return compound;
    }

    private static Map<ResourceLocation, Glyph> readPayload(NBTTagCompound compound, boolean preserveUnknownIds) {
        Map<ResourceLocation, Glyph> result = new LinkedHashMap<>();
        if (compound == null || compound.getInteger(VERSION_KEY) != DATA_VERSION) {
            return result;
        }
        NBTTagList entries = compound.getTagList(ENTRIES_KEY, NBT.TAG_COMPOUND);
        int count = Math.min(entries.tagCount(), MAX_ENTRIES);
        SpellSnapshot snapshot = safeSnapshot();
        for (int index = 0; index < count; index++) {
            NBTTagCompound tag = entries.getCompoundTagAt(index);
            ResourceLocation id = parseId(tag.getString(ID_KEY));
            String name = bounded(tag.getString(NAME_KEY), MAX_NAME_LENGTH);
            String description = bounded(tag.getString(DESCRIPTION_KEY), MAX_DESCRIPTION_LENGTH);
            if (id == null || name.isEmpty()
                || description.isEmpty()
                || (!preserveUnknownIds && (snapshot == null || snapshot.get(id) == null))) {
                continue;
            }
            result.putIfAbsent(id, new Glyph(name, description));
        }
        return result;
    }

    private static SpellSnapshot safeSnapshot() {
        try {
            return SpellDataManager.current();
        } catch (IllegalStateException ignored) {
            return null;
        }
    }

    private static World canonicalStorageWorld(World world) {
        World overworld = DimensionManager.getWorld(0);
        return overworld == null ? world : overworld;
    }

    private static long mixSeed(long worldSeed, String spellId) {
        long hash = 0xcbf29ce484222325L;
        for (int index = 0; index < spellId.length(); index++) {
            hash ^= spellId.charAt(index);
            hash *= 0x100000001b3L;
        }
        return worldSeed ^ Long.rotateLeft(hash, 23) ^ 0x5deece66dL;
    }

    private static String generateName(Random random) {
        return generateWords(random, 2 + random.nextInt(2), 3, 7);
    }

    private static String generateDescription(Random random) {
        return generateWords(random, 8 + random.nextInt(16), 2, 8);
    }

    private static String generateWords(Random random, int count, int minimumLength, int maximumLength) {
        StringBuilder result = new StringBuilder();
        for (int word = 0; word < count; word++) {
            if (word > 0) {
                result.append(' ');
            }
            int length = minimumLength + random.nextInt(maximumLength - minimumLength + 1);
            for (int character = 0; character < length; character++) {
                result.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
        }
        return result.toString();
    }

    private static ResourceLocation parseId(String value) {
        if (value == null || value.length() > 256
            || !ID.matcher(value)
                .matches()
            || value.contains("..")
            || value.endsWith("/")
            || value.contains(":/")) {
            return null;
        }
        try {
            return new ResourceLocation(value);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static String bounded(String value, int maximumLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maximumLength ? value : value.substring(0, maximumLength);
    }

    private static String unknownFallback(ResourceLocation spellId) {
        return spellId == null ? "unknown"
            : "unknown " + Integer.toUnsignedString(
                spellId.toString()
                    .hashCode(),
                36);
    }

    static final class Glyph {

        private final String name;
        private final String description;

        Glyph(String name, String description) {
            this.name = Objects.requireNonNull(name, "name");
            this.description = Objects.requireNonNull(description, "description");
        }

        String name() {
            return name;
        }

        String description() {
            return description;
        }
    }
}
