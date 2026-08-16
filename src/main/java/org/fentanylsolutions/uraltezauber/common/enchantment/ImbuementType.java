package org.fentanylsolutions.uraltezauber.common.enchantment;

import net.minecraft.enchantment.Enchantment;

public enum ImbuementType {

    MAGIC_SWORD("magic_sword"),
    MAGIC_BOW("magic_bow"),
    FLAMING_WEAPON("flaming_weapon"),
    FREEZING_WEAPON("freezing_weapon");

    private final String key;

    ImbuementType(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public Enchantment enchantment() {
        return switch (this) {
            case MAGIC_SWORD -> ModEnchantments.magicSword;
            case MAGIC_BOW -> ModEnchantments.magicBow;
            case FLAMING_WEAPON -> ModEnchantments.flamingWeapon;
            case FREEZING_WEAPON -> ModEnchantments.freezingWeapon;
        };
    }
}
