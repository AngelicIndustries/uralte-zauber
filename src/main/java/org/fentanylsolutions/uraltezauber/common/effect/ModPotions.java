package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.potion.Potion;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ModPotions {

    public static PotionFrost frost;
    public static PotionMagicEffect mindTrick;

    public static void register() {
        int id = requireAvailable("Frostbite", "frostPotionId", GameplayConfig.frostPotionId);
        frost = new PotionFrost(id, GameplayConfig.frostSlownessPerLevel);

        id = requireAvailable("Mind Trick", "mindTrickPotionId", GameplayConfig.mindTrickPotionId);
        mindTrick = new PotionMagicEffect(
            id,
            true,
            0x601683,
            "potion.uraltezauber.mind_trick",
            "textures/gui/potion_icons/mind_trick.png");
    }

    private static int requireAvailable(String effectName, String configField, int id) {
        if (id < 0 || id >= Potion.potionTypes.length) {
            throw new IllegalStateException(
                effectName + " potion ID "
                    + id
                    + " is outside the available 0-"
                    + (Potion.potionTypes.length - 1)
                    + " range");
        }
        Potion occupant = Potion.potionTypes[id];
        if (occupant != null) {
            throw new IllegalStateException(
                effectName + " potion ID "
                    + id
                    + " is already occupied by "
                    + occupant.getName()
                    + "; change "
                    + configField
                    + " in the Uralte Zauber gameplay config");
        }
        return id;
    }

    private ModPotions() {}
}
