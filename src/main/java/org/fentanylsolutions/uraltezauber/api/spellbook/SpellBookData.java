package org.fentanylsolutions.uraltezauber.api.spellbook;

import java.util.Objects;
import java.util.regex.Pattern;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/**
 * Compact, versioned storage for the spell contained in a spell book.
 */
public final class SpellBookData {

    public static final int DATA_VERSION = 1;

    private static final String STATE_KEY = UralteZauber.MODID + ":spell_book";
    private static final String VERSION_KEY = "v";
    private static final String SPELL_KEY = "id";
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

    public static ResourceLocation getSpellId(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        NBTTagCompound root = stack.getTagCompound();
        if (root == null || !root.hasKey(STATE_KEY, NBT.TAG_COMPOUND)) {
            return null;
        }
        NBTTagCompound state = root.getCompoundTag(STATE_KEY);
        if (state.getInteger(VERSION_KEY) != DATA_VERSION || !state.hasKey(SPELL_KEY, NBT.TAG_STRING)) {
            return null;
        }
        try {
            return parseId(state.getString(SPELL_KEY));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static void setSpellId(ItemStack stack, ResourceLocation spellId) {
        Objects.requireNonNull(stack, "stack");
        if (spellId == null) {
            clear(stack);
            return;
        }

        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger(VERSION_KEY, DATA_VERSION);
        state.setString(SPELL_KEY, spellId.toString());
        root.setTag(STATE_KEY, state);
    }

    public static void clear(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            return;
        }
        root.removeTag(STATE_KEY);
        if (root.hasNoTags()) {
            stack.setTagCompound(null);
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

    private SpellBookData() {}
}
