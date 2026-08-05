package org.fentanylsolutions.uraltezauber.common.enchantment;

import java.util.UUID;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** Compact, bounded item state for temporary spell-applied enchantments. */
public final class ItemImbuementData {

    private static final String ROOT_KEY = "uraltezauber:imbuements";
    private static final String VERSION_KEY = "v";
    private static final String EXPIRES_AT_KEY = "expires_at";
    private static final String OWNER_MOST_KEY = "owner_most";
    private static final String OWNER_LEAST_KEY = "owner_least";
    private static final int VERSION = 1;

    public static void apply(ItemStack stack, ImbuementType type, UUID owner, long expiresAt, int level) {
        if (stack == null || type == null || owner == null || expiresAt < 0 || level < 1) {
            throw new IllegalArgumentException("Invalid temporary imbuement");
        }
        Enchantment enchantment = requireEnchantment(type);
        removeEnchantment(stack, enchantment.effectId);
        stack.addEnchantment(enchantment, Math.min(level, enchantment.getMaxLevel()));

        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        NBTTagCompound imbuements = root.hasKey(ROOT_KEY, 10) && root.getCompoundTag(ROOT_KEY)
            .getInteger(VERSION_KEY) == VERSION ? root.getCompoundTag(ROOT_KEY) : new NBTTagCompound();
        imbuements.setInteger(VERSION_KEY, VERSION);
        NBTTagCompound entry = new NBTTagCompound();
        entry.setLong(EXPIRES_AT_KEY, expiresAt);
        entry.setLong(OWNER_MOST_KEY, owner.getMostSignificantBits());
        entry.setLong(OWNER_LEAST_KEY, owner.getLeastSignificantBits());
        imbuements.setTag(type.key(), entry);
        root.setTag(ROOT_KEY, imbuements);
    }

    public static boolean isActive(ItemStack stack, ImbuementType type, UUID owner, long worldTime) {
        NBTTagCompound entry = entry(stack, type);
        return entry != null && entry.getLong(EXPIRES_AT_KEY) > worldTime
            && owner != null
            && entry.getLong(OWNER_MOST_KEY) == owner.getMostSignificantBits()
            && entry.getLong(OWNER_LEAST_KEY) == owner.getLeastSignificantBits()
            && enchantmentLevel(stack, type) > 0;
    }

    public static int getActiveLevel(ItemStack stack, ImbuementType type, UUID owner, long worldTime) {
        return isActive(stack, type, owner, worldTime) ? enchantmentLevel(stack, type) : 0;
    }

    /** Removes expired, owner-mismatched, malformed, and markerless UZ imbuements. */
    public static boolean sanitize(ItemStack stack, UUID owner, long worldTime) {
        if (stack == null) {
            return false;
        }
        NBTTagCompound root = stack.getTagCompound();
        if (root != null && root.hasKey(ROOT_KEY, 10)
            && root.getCompoundTag(ROOT_KEY)
                .getInteger(VERSION_KEY) != VERSION) {
            return stripAll(stack);
        }
        boolean changed = false;
        for (ImbuementType type : ImbuementType.values()) {
            NBTTagCompound entry = entry(stack, type);
            boolean valid = entry != null && entry.hasKey(EXPIRES_AT_KEY, 99)
                && entry.hasKey(OWNER_MOST_KEY, 99)
                && entry.hasKey(OWNER_LEAST_KEY, 99)
                && entry.getLong(EXPIRES_AT_KEY) > worldTime
                && owner != null
                && entry.getLong(OWNER_MOST_KEY) == owner.getMostSignificantBits()
                && entry.getLong(OWNER_LEAST_KEY) == owner.getLeastSignificantBits();
            int level = enchantmentLevel(stack, type);
            if (!valid && (entry != null || level > 0)) {
                changed |= remove(stack, type);
            } else if (valid && level <= 0) {
                changed |= removeMarker(stack, type);
            }
        }
        return changed;
    }

    public static boolean stripAll(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        boolean changed = false;
        for (ImbuementType type : ImbuementType.values()) {
            changed |= removeEnchantment(stack, requireEnchantment(type).effectId);
        }
        NBTTagCompound root = stack.getTagCompound();
        if (root != null && root.hasKey(ROOT_KEY)) {
            root.removeTag(ROOT_KEY);
            changed = true;
            if (root.hasNoTags()) {
                stack.setTagCompound(null);
            }
        }
        return changed;
    }

    private static boolean remove(ItemStack stack, ImbuementType type) {
        boolean changed = removeEnchantment(stack, requireEnchantment(type).effectId);
        return removeMarker(stack, type) || changed;
    }

    private static boolean removeMarker(ItemStack stack, ImbuementType type) {
        NBTTagCompound root = stack.getTagCompound();
        if (root == null || !root.hasKey(ROOT_KEY, 10)) {
            return false;
        }
        NBTTagCompound imbuements = root.getCompoundTag(ROOT_KEY);
        if (!imbuements.hasKey(type.key())) {
            return false;
        }
        imbuements.removeTag(type.key());
        if (onlyVersionRemains(imbuements)) {
            root.removeTag(ROOT_KEY);
        } else {
            root.setTag(ROOT_KEY, imbuements);
        }
        if (root.hasNoTags()) {
            stack.setTagCompound(null);
        }
        return true;
    }

    private static boolean onlyVersionRemains(NBTTagCompound compound) {
        return compound.hasNoTags() || (compound.func_150296_c()
            .size() == 1 && compound.hasKey(VERSION_KEY));
    }

    private static NBTTagCompound entry(ItemStack stack, ImbuementType type) {
        if (stack == null || stack.getTagCompound() == null
            || !stack.getTagCompound()
                .hasKey(ROOT_KEY, 10)) {
            return null;
        }
        NBTTagCompound imbuements = stack.getTagCompound()
            .getCompoundTag(ROOT_KEY);
        return imbuements.getInteger(VERSION_KEY) == VERSION && imbuements.hasKey(type.key(), 10)
            ? imbuements.getCompoundTag(type.key())
            : null;
    }

    private static int enchantmentLevel(ItemStack stack, ImbuementType type) {
        Enchantment enchantment = requireEnchantment(type);
        NBTTagList enchantments = stack == null ? null : stack.getEnchantmentTagList();
        if (enchantments == null) {
            return 0;
        }
        for (int index = 0; index < enchantments.tagCount(); index++) {
            NBTTagCompound tag = enchantments.getCompoundTagAt(index);
            if ((tag.getShort("id") & 0xffff) == enchantment.effectId) {
                return tag.getShort("lvl") & 0xffff;
            }
        }
        return 0;
    }

    private static boolean removeEnchantment(ItemStack stack, int enchantmentId) {
        NBTTagList enchantments = stack == null ? null : stack.getEnchantmentTagList();
        if (enchantments == null) {
            return false;
        }
        boolean changed = false;
        for (int index = enchantments.tagCount() - 1; index >= 0; index--) {
            if ((enchantments.getCompoundTagAt(index)
                .getShort("id") & 0xffff) == enchantmentId) {
                enchantments.removeTag(index);
                changed = true;
            }
        }
        if (changed && enchantments.tagCount() == 0 && stack.getTagCompound() != null) {
            stack.getTagCompound()
                .removeTag("ench");
            if (stack.getTagCompound()
                .hasNoTags()) {
                stack.setTagCompound(null);
            }
        }
        return changed;
    }

    private static Enchantment requireEnchantment(ImbuementType type) {
        Enchantment enchantment = type.enchantment();
        if (enchantment == null) {
            throw new IllegalStateException("Uralte Zauber enchantments have not been registered");
        }
        return enchantment;
    }

    private ItemImbuementData() {}
}
