package org.fentanylsolutions.uraltezauber.common.enchantment;

import net.minecraft.entity.EnumCreatureAttribute;

final class EnchantmentMagicSword extends EnchantmentTimedImbuement {

    EnchantmentMagicSword(int id) {
        super(id, 1);
        setName("uraltezauber.magic_sword");
    }

    @Override
    public float func_152376_a(int level, EnumCreatureAttribute creatureType) {
        return level * 1.25F;
    }
}
