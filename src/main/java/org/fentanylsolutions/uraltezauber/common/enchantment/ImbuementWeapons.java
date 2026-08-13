package org.fentanylsolutions.uraltezauber.common.enchantment;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.common.item.ItemStackConfigMatcher;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ImbuementWeapons {

    public static ImbuementType typeOf(ItemStack stack) {
        if (isSword(stack)) {
            return ImbuementType.MAGIC_SWORD;
        }
        if (isBow(stack)) {
            return ImbuementType.MAGIC_BOW;
        }
        return null;
    }

    public static boolean isSword(ItemStack stack) {
        return ItemStackConfigMatcher.matches(stack, GameplayConfig.imbueWeaponSwordWhitelist);
    }

    public static boolean isBow(ItemStack stack) {
        return ItemStackConfigMatcher.matches(stack, GameplayConfig.imbueWeaponBowWhitelist);
    }

    public static boolean isWeapon(ItemStack stack) {
        return isSword(stack) || isBow(stack);
    }

    public static double bowDamage(double originalDamage, int level) {
        return originalDamage + level * 0.5D + 0.5D;
    }

    private ImbuementWeapons() {}
}
