package org.fentanylsolutions.uraltezauber.api.wand;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/**
 * Versioned, sparse upgrade levels stored independently from mutable wand
 * state.
 */
public final class WandUpgradeData {

    public static final int DATA_VERSION = 1;

    private static final int MAX_STORED_ENTRIES = 256;
    private static final String STATE_KEY = UralteZauber.MODID + ":wand_upgrades";
    private static final String VERSION_KEY = "v";
    private static final String ENTRIES_KEY = "entries";
    private static final String ID_KEY = "id";
    private static final String LEVEL_KEY = "level";
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

    public static int getLevel(ItemStack stack, ResourceLocation id) {
        Objects.requireNonNull(id, "id");
        Integer level = readLevels(stack).get(id);
        return level == null ? 0 : level;
    }

    /**
     * Counts registered and temporarily unknown upgrades alike, preventing an
     * absent add-on from silently freeing upgrade capacity.
     */
    public static int getTotalLevel(ItemStack stack) {
        long total = 0;
        for (int level : readLevels(stack).values()) {
            total += level;
            if (total >= Integer.MAX_VALUE) {
                return Integer.MAX_VALUE;
            }
        }
        return (int) total;
    }

    public static Map<ResourceLocation, Integer> getLevels(ItemStack stack) {
        return Collections.unmodifiableMap(readLevels(stack));
    }

    public static void setLevel(ItemStack stack, ResourceLocation id, int level) {
        requireStack(stack);
        Objects.requireNonNull(id, "id");
        Map<ResourceLocation, Integer> levels = readLevels(stack);
        if (level <= 0) {
            levels.remove(id);
        } else {
            levels.put(id, level);
        }
        writeLevels(stack, levels);
    }

    public static int increment(ItemStack stack, ResourceLocation id) {
        int current = getLevel(stack, id);
        if (current == Integer.MAX_VALUE) {
            throw new ArithmeticException("Wand upgrade level overflow: " + id);
        }
        int updated = current + 1;
        setLevel(stack, id, updated);
        return updated;
    }

    private static Map<ResourceLocation, Integer> readLevels(ItemStack stack) {
        requireStack(stack);
        Map<ResourceLocation, Integer> levels = new LinkedHashMap<>();
        NBTTagCompound root = stack.getTagCompound();
        if (root == null || !root.hasKey(STATE_KEY, NBT.TAG_COMPOUND)) {
            return levels;
        }
        NBTTagCompound state = root.getCompoundTag(STATE_KEY);
        if (state.getInteger(VERSION_KEY) != DATA_VERSION) {
            return levels;
        }
        NBTTagList entries = state.getTagList(ENTRIES_KEY, NBT.TAG_COMPOUND);
        int count = Math.min(entries.tagCount(), MAX_STORED_ENTRIES);
        for (int index = 0; index < count; index++) {
            NBTTagCompound entry = entries.getCompoundTagAt(index);
            ResourceLocation id = readId(entry.getString(ID_KEY));
            int level = entry.getInteger(LEVEL_KEY);
            if (id != null && level > 0) {
                levels.put(id, level);
            }
        }
        return levels;
    }

    private static void writeLevels(ItemStack stack, Map<ResourceLocation, Integer> levels) {
        NBTTagCompound root = stack.getTagCompound();
        if (levels.isEmpty()) {
            if (root != null) {
                root.removeTag(STATE_KEY);
                if (root.hasNoTags()) {
                    stack.setTagCompound(null);
                }
            }
            return;
        }
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }

        List<Map.Entry<ResourceLocation, Integer>> sorted = new ArrayList<>(levels.entrySet());
        sorted.sort(
            Comparator.comparing(
                entry -> entry.getKey()
                    .toString()));
        NBTTagList entries = new NBTTagList();
        for (Map.Entry<ResourceLocation, Integer> stored : sorted) {
            if (stored.getValue() <= 0) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString(
                ID_KEY,
                stored.getKey()
                    .toString());
            entry.setInteger(LEVEL_KEY, stored.getValue());
            entries.appendTag(entry);
        }
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger(VERSION_KEY, DATA_VERSION);
        state.setTag(ENTRIES_KEY, entries);
        root.setTag(STATE_KEY, state);
    }

    private static ResourceLocation readId(String value) {
        if (value == null || value.isEmpty()
            || value.indexOf(':') <= 0
            || value.indexOf(':') != value.lastIndexOf(':')) {
            return null;
        }
        int separator = value.indexOf(':');
        String namespace = value.substring(0, separator);
        String path = value.substring(separator + 1);
        if (!NAMESPACE.matcher(namespace)
            .matches()
            || !PATH.matcher(path)
                .matches()
            || path.startsWith("/")
            || path.endsWith("/")
            || path.contains("..")) {
            return null;
        }
        return new ResourceLocation(namespace, path);
    }

    private static void requireStack(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
    }

    private WandUpgradeData() {}
}
