package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.potion.Potion;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ModPotions {

    public static PotionFrost frost;

    public static void register() {
        int id = GameplayConfig.frostPotionId;
        if (id < 0 || id >= Potion.potionTypes.length) {
            throw new IllegalStateException(
                "Frost potion ID " + id + " is outside the available 0-" + (Potion.potionTypes.length - 1) + " range");
        }
        Potion occupant = Potion.potionTypes[id];
        if (occupant != null) {
            throw new IllegalStateException(
                "Frost potion ID " + id
                    + " is already occupied by "
                    + occupant.getName()
                    + "; change frostPotionId in the Uralte Zauber gameplay config");
        }
        frost = new PotionFrost(id, GameplayConfig.frostSlownessPerLevel);
    }

    private ModPotions() {}
}
