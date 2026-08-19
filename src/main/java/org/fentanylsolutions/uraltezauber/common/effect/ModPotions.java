package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.potion.Potion;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ModPotions {

    public static PotionFrost frost;
    public static PotionMagicEffect mindTrick;
    public static PotionMagicEffect fear;
    public static PotionMagicEffect sixthSense;
    public static PotionOakflesh oakflesh;
    public static PotionFireskin fireskin;
    public static PotionIceShroud iceShroud;
    public static PotionStaticAura staticAura;
    public static PotionMindControl mindControl;
    public static PotionDecay decay;
    public static PotionSoulbinding soulbinding;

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

        id = requireAvailable("Fear", "fearPotionId", GameplayConfig.fearPotionId);
        fear = new PotionMagicEffect(
            id,
            true,
            0xbd0100,
            "potion.uraltezauber.fear",
            "textures/gui/potion_icons/fear.png");

        id = requireAvailable("Sixth Sense", "sixthSensePotionId", GameplayConfig.sixthSensePotionId);
        sixthSense = new PotionMagicEffect(
            id,
            false,
            0xc6ff01,
            "potion.uraltezauber.sixth_sense",
            "textures/gui/potion_icons/sixth_sense.png");

        id = requireAvailable("Oakflesh", "oakfleshPotionId", GameplayConfig.oakfleshPotionId);
        oakflesh = new PotionOakflesh(id, GameplayConfig.fleshSpellsCauseSlowness, GameplayConfig.oakfleshHealthBonus);

        id = requireAvailable("Fireskin", "fireskinPotionId", GameplayConfig.fireskinPotionId);
        fireskin = new PotionFireskin(id);

        id = requireAvailable("Ice Shroud", "iceShroudPotionId", GameplayConfig.iceShroudPotionId);
        iceShroud = new PotionIceShroud(id);

        id = requireAvailable("Static Aura", "staticAuraPotionId", GameplayConfig.staticAuraPotionId);
        staticAura = new PotionStaticAura(id);

        id = requireAvailable("Mind Control", "mindControlPotionId", GameplayConfig.mindControlPotionId);
        mindControl = new PotionMindControl(id);

        id = requireAvailable("Decay", "decayPotionId", GameplayConfig.decayPotionId);
        decay = new PotionDecay(id);

        id = requireAvailable("Curse of Soulbinding", "soulbindingPotionId", GameplayConfig.soulbindingPotionId);
        soulbinding = new PotionSoulbinding(id);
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
