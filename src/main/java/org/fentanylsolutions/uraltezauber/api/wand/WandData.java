package org.fentanylsolutions.uraltezauber.api.wand;

import java.util.Objects;
import java.util.regex.Pattern;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/**
 * Compact, versioned storage shared by all compatible wand items.
 *
 * <p>
 * The absence of this mod's compound represents a full wand with the default
 * spell selected. This keeps untouched stacks free of redundant NBT.
 * </p>
 */
public final class WandData {

    public static final int DATA_VERSION = 1;
    public static final ResourceLocation DEFAULT_SPELL = new ResourceLocation(UralteZauber.MODID, "magic_missile");

    private static final String STATE_KEY = UralteZauber.MODID + ":wand";
    private static final String VERSION_KEY = "v";
    private static final String MANA_KEY = "mana";
    private static final String SPELL_KEY = "spell";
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

    public static void setMana(ItemStack stack, int capacity, int mana) {
        requireStack(stack);
        requireCapacity(capacity);
        writeCanonicalState(stack, capacity, mana, getSelectedSpell(stack));
    }

    public static boolean consumeMana(ItemStack stack, int capacity, int amount) {
        requireStack(stack);
        requireCapacity(capacity);
        if (amount < 0) {
            throw new IllegalArgumentException("Mana amount must be non-negative");
        }
        int mana = getMana(stack, capacity);
        if (mana < amount) {
            return false;
        }
        writeCanonicalState(stack, capacity, mana - amount, getSelectedSpell(stack));
        return true;
    }

    public static ResourceLocation getSelectedSpell(ItemStack stack) {
        requireStack(stack);
        NBTTagCompound state = getReadableState(stack);
        if (state == null || !state.hasKey(SPELL_KEY, NBT.TAG_STRING)) {
            return DEFAULT_SPELL;
        }
        try {
            return parseId(state.getString(SPELL_KEY));
        } catch (IllegalArgumentException ignored) {
            return DEFAULT_SPELL;
        }
    }

    public static void setSelectedSpell(ItemStack stack, int capacity, ResourceLocation spellId) {
        requireStack(stack);
        requireCapacity(capacity);
        writeCanonicalState(stack, capacity, getMana(stack, capacity), Objects.requireNonNull(spellId, "spellId"));
    }

    /**
     * Rewrites this mod's state into its minimal current representation.
     */
    public static void sanitize(ItemStack stack, int capacity) {
        requireStack(stack);
        requireCapacity(capacity);
        writeCanonicalState(stack, capacity, getMana(stack, capacity), getSelectedSpell(stack));
    }

    private static NBTTagCompound getReadableState(ItemStack stack) {
        NBTTagCompound root = stack.getTagCompound();
        if (root == null || !root.hasKey(STATE_KEY, NBT.TAG_COMPOUND)) {
            return null;
        }
        NBTTagCompound state = root.getCompoundTag(STATE_KEY);
        return state.getInteger(VERSION_KEY) == DATA_VERSION ? state : null;
    }

    private static void writeCanonicalState(ItemStack stack, int capacity, int mana, ResourceLocation spellId) {
        int clampedMana = clamp(mana, 0, capacity);
        ResourceLocation selectedSpell = Objects.requireNonNull(spellId, "spellId");
        boolean defaultMana = clampedMana == capacity;
        boolean defaultSpell = DEFAULT_SPELL.equals(selectedSpell);

        NBTTagCompound root = stack.getTagCompound();
        if (defaultMana && defaultSpell) {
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
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger(VERSION_KEY, DATA_VERSION);
        if (!defaultMana) {
            state.setInteger(MANA_KEY, clampedMana);
        }
        if (!defaultSpell) {
            state.setString(SPELL_KEY, selectedSpell.toString());
        }
        root.setTag(STATE_KEY, state);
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

    private static ItemStack requireStack(ItemStack stack) {
        return Objects.requireNonNull(stack, "stack");
    }

    private static int requireCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Mana capacity must be positive");
        }
        return capacity;
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(value, maximum));
    }

    private WandData() {}
}
