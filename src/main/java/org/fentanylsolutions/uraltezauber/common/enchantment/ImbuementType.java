package org.fentanylsolutions.uraltezauber.common.enchantment;

import net.minecraft.enchantment.Enchantment;

public enum ImbuementType {

    MAGIC_SWORD("magic_sword"),
    MAGIC_BOW("magic_bow");

    private final String key;

    ImbuementType(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public Enchantment enchantment() {
        return this == MAGIC_SWORD ? ModEnchantments.magicSword : ModEnchantments.magicBow;
    }
}
