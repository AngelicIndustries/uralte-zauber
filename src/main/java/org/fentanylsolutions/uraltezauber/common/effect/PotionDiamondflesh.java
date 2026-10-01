package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.SharedMonsterAttributes;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class PotionDiamondflesh extends PotionSynchronizedMagic {

    PotionDiamondflesh(int id) {
        super(id, false, 0, "diamondflesh");
        if (GameplayConfig.fleshSpellsCauseSlowness)
            func_111184_a(SharedMonsterAttributes.movementSpeed, "c7fa1d3c-b426-40ee-8a5b-21caccc34a57", -0.1, 2);
    }
}
