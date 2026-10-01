package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.SharedMonsterAttributes;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class PotionIronflesh extends PotionSynchronizedMagic {

    PotionIronflesh(int id) {
        super(id, false, 0, "ironflesh");
        if (GameplayConfig.fleshSpellsCauseSlowness) {
            func_111184_a(SharedMonsterAttributes.movementSpeed, "fe607d55-50e3-4f4f-a959-6571503f92f4", -0.1, 2);
        }
        func_111184_a(SharedMonsterAttributes.knockbackResistance, "6f78206e-8dd4-4d44-9792-d7a882111951", 0.3, 0);
    }
}
