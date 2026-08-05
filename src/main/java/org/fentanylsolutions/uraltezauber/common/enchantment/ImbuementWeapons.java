package org.fentanylsolutions.uraltezauber.common.enchantment;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.common.item.ItemStackConfigMatcher;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ImbuementWeapons {

    public static ImbuementType typeOf(ItemStack stack) {
        if (ItemStackConfigMatcher.matches(stack, GameplayConfig.imbueWeaponSwordWhitelist)) {
            return ImbuementType.MAGIC_SWORD;
        }
        if (ItemStackConfigMatcher.matches(stack, GameplayConfig.imbueWeaponBowWhitelist)) {
            return ImbuementType.MAGIC_BOW;
        }
        return null;
    }

    public static double bowDamage(double originalDamage, int level) {
        return originalDamage + level * 0.5D + 0.5D;
    }

    private ImbuementWeapons() {}
}
