package org.fentanylsolutions.uraltezauber.api.wand;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/**
 * Compact, versioned storage shared by all compatible wand items.
 *
 * <p>
 * The absence of this mod's compound represents a full wand with Magic Missile
 * in its first slot and all other slots empty. Only slots which differ from
 * that implicit layout are serialized.
 * </p>
 */
public final class WandData {

    public static final int DATA_VERSION = 4;
    public static final ResourceLocation DEFAULT_SPELL = new ResourceLocation(UralteZauber.MODID, "magic_missile");
    public static final ResourceLocation EMPTY_SPELL = new ResourceLocation(UralteZauber.MODID, "none");

    private static final int LEGACY_DATA_VERSION = 1;
    private static final int COOLDOWN_DATA_VERSION = 3;
    private static final String STATE_KEY = UralteZauber.MODID + ":wand";
    private static final String VERSION_KEY = "v";
    private static final String MANA_KEY = "mana";
    private static final String LEGACY_SPELL_KEY = "spell";
    private static final String SLOTS_KEY = "slots";
    private static final String SLOT_INDEX_KEY = "i";
    private static final String SLOT_SPELL_KEY = "id";
    private static final String SELECTED_SLOT_KEY = "selected";
    private static final String COOLDOWN_KEY = "cooldown";
    private static final String MAX_COOLDOWN_KEY = "maxCooldown";
    private static final String PROGRESSION_KEY = "progression";
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

    public static int getMana(ItemStack stack, int capacity) {
        requireStack(stack);
        requireCapacity(capacity);
        NBTTagCompound state = getReadableState(stack);
        if (state == null || !state.hasKey(MANA_KEY, NBT.TAG_ANY_NUMERIC)) {
            return capacity;
        }
        return clamp(state.getInteger(MANA_KEY), 0, capacity);
    }

    public static void setMana(ItemStack stack, int capacity, int slotCount, int mana) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        List<ResourceLocation> spells = readSpells(stack, slotCount);
        Cooldowns cooldowns = readCooldowns(stack, slotCount);
        writeCanonicalState(stack, capacity, mana, spells, readSelectedSlot(stack, spells), cooldowns);
    }

    public static boolean consumeMana(ItemStack stack, int capacity, int slotCount, int amount) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        if (amount < 0) {
            throw new IllegalArgumentException("Mana amount must be non-negative");
        }
        int mana = getMana(stack, capacity);
        if (mana < amount) {
            return false;
        }
        List<ResourceLocation> spells = readSpells(stack, slotCount);
        Cooldowns cooldowns = readCooldowns(stack, slotCount);
        writeCanonicalState(stack, capacity, mana - amount, spells, readSelectedSlot(stack, spells), cooldowns);
        return true;
    }

    public static int getProgression(ItemStack stack) {
        requireStack(stack);
        NBTTagCompound state = getReadableState(stack);
        return state == null || !state.hasKey(PROGRESSION_KEY, NBT.TAG_ANY_NUMERIC) ? 0
            : Math.max(0, state.getInteger(PROGRESSION_KEY));
    }

    public static void setProgression(ItemStack stack, int capacity, int slotCount, int progression) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        List<ResourceLocation> spells = readSpells(stack, slotCount);
        writeCanonicalState(
            stack,
            capacity,
            getMana(stack, capacity),
            spells,
            readSelectedSlot(stack, spells),
            readCooldowns(stack, slotCount),
            Math.max(0, progression));
    }

    /**
     * Adds progression without allowing malformed or extreme inputs to wrap
     * the stored value.
     *
     * @return the updated progression
     */
    public static int addProgression(ItemStack stack, int capacity, int slotCount, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Progression amount must be non-negative");
        }
        int current = getProgression(stack);
        int updated = amount > Integer.MAX_VALUE - current ? Integer.MAX_VALUE : current + amount;
        setProgression(stack, capacity, slotCount, updated);
        return updated;
    }

    public static List<ResourceLocation> getSpells(ItemStack stack, int slotCount) {
        requireStack(stack);
        requireSlotCount(slotCount);
        return Collections.unmodifiableList(readSpells(stack, slotCount));
    }

    public static int getInstalledSpellCount(ItemStack stack, int slotCount) {
        int installed = 0;
        for (ResourceLocation spell : getSpells(stack, slotCount)) {
            if (!EMPTY_SPELL.equals(spell)) {
                installed++;
            }
        }
        return installed;
    }

    public static int getSelectedSlot(ItemStack stack, int slotCount) {
        requireStack(stack);
        requireSlotCount(slotCount);
        List<ResourceLocation> spells = readSpells(stack, slotCount);
        return readSelectedSlot(stack, spells);
    }

    public static ResourceLocation getSelectedSpell(ItemStack stack, int slotCount) {
        List<ResourceLocation> spells = getSpells(stack, slotCount);
        return spells.get(readSelectedSlot(stack, spells));
    }

    public static void setSpell(ItemStack stack, int capacity, int slotCount, int slot, ResourceLocation spellId) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        requireSlot(slot, slotCount);
        List<ResourceLocation> spells = readSpells(stack, slotCount);
        int selected = readSelectedSlot(stack, spells);
        Cooldowns cooldowns = readCooldowns(stack, slotCount);
        ResourceLocation previous = spells.get(slot);
        spells.set(slot, Objects.requireNonNull(spellId, "spellId"));
        if (!previous.equals(spellId)) {
            cooldowns.clear(slot);
        }
        writeCanonicalState(stack, capacity, getMana(stack, capacity), spells, selected, cooldowns);
    }

    public static void setSpells(ItemStack stack, int capacity, int slotCount, List<ResourceLocation> spellIds) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        Objects.requireNonNull(spellIds, "spellIds");
        if (spellIds.size() != slotCount) {
            throw new IllegalArgumentException("Spell layout size must match the wand's spell slot count");
        }
        List<ResourceLocation> spells = new ArrayList<>(slotCount);
        for (ResourceLocation spellId : spellIds) {
            spells.add(Objects.requireNonNull(spellId, "spellId"));
        }
        List<ResourceLocation> current = readSpells(stack, slotCount);
        Cooldowns cooldowns = readCooldowns(stack, slotCount);
        for (int slot = 0; slot < slotCount; slot++) {
            if (!current.get(slot)
                .equals(spells.get(slot))) {
                cooldowns.clear(slot);
            }
        }
        writeCanonicalState(
            stack,
            capacity,
            getMana(stack, capacity),
            spells,
            readSelectedSlot(stack, current),
            cooldowns);
    }

    public static boolean selectSpell(ItemStack stack, int capacity, int slotCount, int slot) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        if (slot < 0 || slot >= slotCount) {
            return false;
        }
        List<ResourceLocation> spells = readSpells(stack, slotCount);
        writeCanonicalState(stack, capacity, getMana(stack, capacity), spells, slot, readCooldowns(stack, slotCount));
        return true;
    }

    public static boolean cycleSelectedSpell(ItemStack stack, int capacity, int slotCount, int direction) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        if (direction != -1 && direction != 1) {
            throw new IllegalArgumentException("Cycle direction must be -1 or 1");
        }
        List<ResourceLocation> spells = readSpells(stack, slotCount);
        int selected = readSelectedSlot(stack, spells);
        int candidate = Math.floorMod(selected + direction, slotCount);
        writeCanonicalState(
            stack,
            capacity,
            getMana(stack, capacity),
            spells,
            candidate,
            readCooldowns(stack, slotCount));
        return candidate != selected;
    }

    public static int getCooldown(ItemStack stack, int slotCount, int slot) {
        requireStack(stack);
        requireSlotCount(slotCount);
        requireSlot(slot, slotCount);
        return readCooldowns(stack, slotCount).current[slot];
    }

    public static int getSelectedCooldown(ItemStack stack, int slotCount) {
        return getCooldown(stack, slotCount, getSelectedSlot(stack, slotCount));
    }

    public static int getMaximumCooldown(ItemStack stack, int slotCount, int slot) {
        requireStack(stack);
        requireSlotCount(slotCount);
        requireSlot(slot, slotCount);
        return readCooldowns(stack, slotCount).maximum[slot];
    }

    public static int getSelectedMaximumCooldown(ItemStack stack, int slotCount) {
        return getMaximumCooldown(stack, slotCount, getSelectedSlot(stack, slotCount));
    }

    /**
     * Sets both the remaining and initial cooldown for one physical spell slot.
     * A non-positive value clears both values.
     */
    public static void setCooldown(ItemStack stack, int capacity, int slotCount, int slot, int ticks) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        requireSlot(slot, slotCount);
        Cooldowns cooldowns = readCooldowns(stack, slotCount);
        int normalized = Math.max(0, ticks);
        cooldowns.current[slot] = normalized;
        cooldowns.maximum[slot] = normalized;
        List<ResourceLocation> spells = readSpells(stack, slotCount);
        writeCanonicalState(
            stack,
            capacity,
            getMana(stack, capacity),
            spells,
            readSelectedSlot(stack, spells),
            cooldowns);
    }

    /**
     * Decrements every active slot cooldown once. Finished entries are removed
     * together with their maximum snapshot so idle wands return to minimal NBT.
     *
     * @return whether any cooldown changed
     */
    public static boolean decrementCooldowns(ItemStack stack, int capacity, int slotCount) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        Cooldowns cooldowns = readCooldowns(stack, slotCount);
        boolean changed = false;
        for (int slot = 0; slot < slotCount; slot++) {
            if (cooldowns.current[slot] <= 0) {
                continue;
            }
            cooldowns.current[slot]--;
            if (cooldowns.current[slot] == 0) {
                cooldowns.maximum[slot] = 0;
            }
            changed = true;
        }
        if (changed) {
            List<ResourceLocation> spells = readSpells(stack, slotCount);
            writeCanonicalState(
                stack,
                capacity,
                getMana(stack, capacity),
                spells,
                readSelectedSlot(stack, spells),
                cooldowns);
        }
        return changed;
    }

    /**
     * Rewrites this mod's state into its minimal current representation.
     */
    public static void sanitize(ItemStack stack, int capacity, int slotCount) {
        requireStack(stack);
        requireCapacity(capacity);
        requireSlotCount(slotCount);
        List<ResourceLocation> spells = readSpells(stack, slotCount);
        writeCanonicalState(
            stack,
            capacity,
            getMana(stack, capacity),
            spells,
            readSelectedSlot(stack, spells),
            readCooldowns(stack, slotCount));
    }

    private static List<ResourceLocation> readSpells(ItemStack stack, int slotCount) {
        List<ResourceLocation> spells = defaultSpells(slotCount);
        NBTTagCompound state = getReadableState(stack);
        if (state == null) {
            return spells;
        }
        int version = state.getInteger(VERSION_KEY);
        if (version == LEGACY_DATA_VERSION) {
            ResourceLocation legacySpell = readId(state, LEGACY_SPELL_KEY);
            if (legacySpell != null) {
                spells.set(0, legacySpell);
            }
            return spells;
        }

        NBTTagList storedSlots = state.getTagList(SLOTS_KEY, NBT.TAG_COMPOUND);
        for (int listIndex = 0; listIndex < storedSlots.tagCount(); listIndex++) {
            NBTTagCompound storedSlot = storedSlots.getCompoundTagAt(listIndex);
            int slot = storedSlot.getInteger(SLOT_INDEX_KEY);
            ResourceLocation spell = readId(storedSlot, SLOT_SPELL_KEY);
            if (slot >= 0 && slot < slotCount && spell != null) {
                spells.set(slot, spell);
            }
        }
        return spells;
    }

    private static int readSelectedSlot(ItemStack stack, List<ResourceLocation> spells) {
        NBTTagCompound state = getReadableState(stack);
        int selected = state == null || state.getInteger(VERSION_KEY) == LEGACY_DATA_VERSION ? 0
            : state.getInteger(SELECTED_SLOT_KEY);
        return normalizeSelectedSlot(spells, selected);
    }

    private static Cooldowns readCooldowns(ItemStack stack, int slotCount) {
        Cooldowns result = new Cooldowns(slotCount);
        NBTTagCompound state = getReadableState(stack);
        if (state == null || state.getInteger(VERSION_KEY) < COOLDOWN_DATA_VERSION) {
            return result;
        }
        int[] storedCurrent = state.getIntArray(COOLDOWN_KEY);
        int[] storedMaximum = state.getIntArray(MAX_COOLDOWN_KEY);
        for (int slot = 0; slot < slotCount; slot++) {
            int current = slot < storedCurrent.length ? Math.max(0, storedCurrent[slot]) : 0;
            if (current == 0) {
                continue;
            }
            int maximum = slot < storedMaximum.length ? Math.max(0, storedMaximum[slot]) : 0;
            result.current[slot] = current;
            result.maximum[slot] = Math.max(current, maximum);
        }
        return result;
    }

    private static int normalizeSelectedSlot(List<ResourceLocation> spells, int selected) {
        return selected >= 0 && selected < spells.size() ? selected : 0;
    }

    private static NBTTagCompound getReadableState(ItemStack stack) {
        NBTTagCompound root = stack.getTagCompound();
        if (root == null || !root.hasKey(STATE_KEY, NBT.TAG_COMPOUND)) {
            return null;
        }
        NBTTagCompound state = root.getCompoundTag(STATE_KEY);
        int version = state.getInteger(VERSION_KEY);
        return version >= LEGACY_DATA_VERSION && version <= DATA_VERSION ? state : null;
    }

    private static void writeCanonicalState(ItemStack stack, int capacity, int mana, List<ResourceLocation> spells,
        int selected, Cooldowns cooldowns) {
        writeCanonicalState(stack, capacity, mana, spells, selected, cooldowns, getProgression(stack));
    }

    private static void writeCanonicalState(ItemStack stack, int capacity, int mana, List<ResourceLocation> spells,
        int selected, Cooldowns cooldowns, int progression) {
        int clampedMana = clamp(mana, 0, capacity);
        int clampedProgression = Math.max(0, progression);
        int normalizedSelected = normalizeSelectedSlot(spells, selected);
        NBTTagList storedSlots = new NBTTagList();
        for (int slot = 0; slot < spells.size(); slot++) {
            ResourceLocation spell = Objects.requireNonNull(spells.get(slot), "spell");
            if (!defaultSpell(slot).equals(spell)) {
                NBTTagCompound storedSlot = new NBTTagCompound();
                storedSlot.setInteger(SLOT_INDEX_KEY, slot);
                storedSlot.setString(SLOT_SPELL_KEY, spell.toString());
                storedSlots.appendTag(storedSlot);
            }
        }

        boolean defaultMana = clampedMana == capacity;
        boolean defaultSlots = storedSlots.tagCount() == 0;
        boolean defaultSelection = normalizedSelected == 0;
        boolean defaultCooldowns = cooldowns.isEmpty();
        boolean defaultProgression = clampedProgression == 0;
        NBTTagCompound root = stack.getTagCompound();
        if (defaultMana && defaultSlots && defaultSelection && defaultCooldowns && defaultProgression) {
            removeState(stack, root);
            return;
        }

        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger(VERSION_KEY, DATA_VERSION);
        if (!defaultMana) {
            state.setInteger(MANA_KEY, clampedMana);
        }
        if (!defaultSlots) {
            state.setTag(SLOTS_KEY, storedSlots);
        }
        if (!defaultSelection) {
            state.setInteger(SELECTED_SLOT_KEY, normalizedSelected);
        }
        if (!defaultCooldowns) {
            state.setIntArray(COOLDOWN_KEY, cooldowns.current);
            state.setIntArray(MAX_COOLDOWN_KEY, cooldowns.maximum);
        }
        if (!defaultProgression) {
            state.setInteger(PROGRESSION_KEY, clampedProgression);
        }
        root.setTag(STATE_KEY, state);
    }

    private static void removeState(ItemStack stack, NBTTagCompound root) {
        if (root != null) {
            root.removeTag(STATE_KEY);
            if (root.hasNoTags()) {
                stack.setTagCompound(null);
            }
        }
    }

    private static List<ResourceLocation> defaultSpells(int slotCount) {
        List<ResourceLocation> spells = new ArrayList<>(slotCount);
        for (int slot = 0; slot < slotCount; slot++) {
            spells.add(defaultSpell(slot));
        }
        return spells;
    }

    private static ResourceLocation defaultSpell(int slot) {
        return slot == 0 ? DEFAULT_SPELL : EMPTY_SPELL;
    }

    private static ResourceLocation readId(NBTTagCompound compound, String key) {
        if (!compound.hasKey(key, NBT.TAG_STRING)) {
            return null;
        }
        try {
            return parseId(compound.getString(key));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static ResourceLocation parseId(String value) {
        if (value == null || value.isEmpty()
            || value.indexOf(':') <= 0
            || value.indexOf(':') != value.lastIndexOf(':')) {
            throw new IllegalArgumentException("Invalid resource ID");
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
            throw new IllegalArgumentException("Invalid resource ID");
        }
        return new ResourceLocation(namespace, path);
    }

    private static void requireStack(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
    }

    private static void requireCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Mana capacity must be positive");
        }
    }

    private static void requireSlotCount(int slotCount) {
        if (slotCount <= 0) {
            throw new IllegalArgumentException("Spell slot count must be positive");
        }
    }

    private static void requireSlot(int slot, int slotCount) {
        if (slot < 0 || slot >= slotCount) {
            throw new IndexOutOfBoundsException("Spell slot is outside the wand's capacity: " + slot);
        }
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(value, maximum));
    }

    private static final class Cooldowns {

        private final int[] current;
        private final int[] maximum;

        private Cooldowns(int slotCount) {
            current = new int[slotCount];
            maximum = new int[slotCount];
        }

        private void clear(int slot) {
            current[slot] = 0;
            maximum[slot] = 0;
        }

        private boolean isEmpty() {
            for (int value : current) {
                if (value > 0) {
                    return false;
                }
            }
            return true;
        }
    }

    private WandData() {}
}
