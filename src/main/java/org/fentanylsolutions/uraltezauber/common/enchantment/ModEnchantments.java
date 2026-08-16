package org.fentanylsolutions.uraltezauber.common.enchantment;

import net.minecraft.enchantment.Enchantment;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ModEnchantments {

    public static Enchantment magicSword;
    public static Enchantment magicBow;
    public static Enchantment flamingWeapon;
    public static Enchantment freezingWeapon;

    public static void register() {
        if (magicSword != null && magicBow != null && flamingWeapon != null && freezingWeapon != null) {
            return;
        }
        if (magicSword != null || magicBow != null || flamingWeapon != null || freezingWeapon != null) {
            throw new IllegalStateException("Uralte Zauber enchantments were only partially registered");
        }
        int swordId = requireAvailable(
            "Magic Sword",
            "magicSwordEnchantmentId",
            GameplayConfig.magicSwordEnchantmentId);
        int bowId = requireAvailable("Magic Bow", "magicBowEnchantmentId", GameplayConfig.magicBowEnchantmentId);
        int flamingId = requireAvailable(
            "Flaming Weapon",
            "flamingWeaponEnchantmentId",
            GameplayConfig.flamingWeaponEnchantmentId);
        int freezingId = requireAvailable(
            "Freezing Weapon",
            "freezingWeaponEnchantmentId",
            GameplayConfig.freezingWeaponEnchantmentId);
        if (swordId == bowId || swordId == flamingId
            || swordId == freezingId
            || bowId == flamingId
            || bowId == freezingId
            || flamingId == freezingId) {
            throw new IllegalStateException("Uralte Zauber temporary enchantments cannot share numeric IDs");
        }
        magicSword = new EnchantmentMagicSword(swordId);
        magicBow = new EnchantmentMagicBow(bowId);
        flamingWeapon = new EnchantmentFlamingWeapon(flamingId);
        freezingWeapon = new EnchantmentFreezingWeapon(freezingId);
    }

    private static int requireAvailable(String name, String configField, int id) {
        if (id < 0 || id >= Enchantment.enchantmentsList.length) {
            throw new IllegalStateException(name + " enchantment ID " + id + " is outside the available range");
        }
        Enchantment occupant = Enchantment.enchantmentsList[id];
        if (occupant != null) {
            throw new IllegalStateException(
                name + " enchantment ID "
                    + id
                    + " is occupied by "
                    + occupant.getName()
                    + "; change "
                    + configField
                    + " in the Uralte Zauber gameplay config");
        }
        return id;
    }

    private ModEnchantments() {}
}
