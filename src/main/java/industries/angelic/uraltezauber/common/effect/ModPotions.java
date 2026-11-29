package industries.angelic.uraltezauber.common.effect;

import net.minecraft.potion.Potion;

import industries.angelic.uraltezauber.config.GameplayConfig;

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
    public static PotionIronflesh ironflesh;
    public static PotionSynchronizedMagic transience;
    public static PotionSynchronizedMagic arcaneJammer;
    public static PotionDiamondflesh diamondflesh;
    public static PotionSynchronizedMagic fontOfMana;
    public static PotionSynchronizedMagic muffle;
    public static PotionSynchronizedMagic ward;
    public static PotionSynchronizedMagic empowerment;
    public static PotionSynchronizedMagic markOfSacrifice;
    public static PotionFrostStep frostStep;
    public static PotionParalysis paralysis;
    public static PotionBulletLevitation bulletLevitation;
    public static PotionPermanentCurse curseOfUndeath, curseOfEnfeeblement;
    public static PotionContainment containment;
    public static PotionSynchronizedMagic mirage;
    public static PotionSynchronizedMagic slowTime;

    public static void register() {
        slowTime = new PotionSynchronizedMagic(
            requireAvailable("Slow Time", "slowTimePotionId", GameplayConfig.slowTimePotionId),
            false,
            0x33cccc,
            "slow_time");
        mirage = new PotionSynchronizedMagic(
            requireAvailable("Mirage", "miragePotionId", GameplayConfig.miragePotionId),
            false,
            0,
            "mirage");
        containment = new PotionContainment(
            requireAvailable("Containment", "containmentPotionId", GameplayConfig.containmentPotionId));
        curseOfUndeath = new PotionPermanentCurse(
            requireAvailable("Curse of Undeath", "undeathPotionId", GameplayConfig.undeathPotionId),
            true);
        curseOfEnfeeblement = new PotionPermanentCurse(
            requireAvailable("Curse of Enfeeblement", "enfeeblementPotionId", GameplayConfig.enfeeblementPotionId),
            false);
        bulletLevitation = new PotionBulletLevitation(
            requireAvailable("Bullet Levitation", "bulletLevitationPotionId", GameplayConfig.bulletLevitationPotionId));
        paralysis = new PotionParalysis(
            requireAvailable("Paralysis", "paralysisPotionId", GameplayConfig.paralysisPotionId));
        frostStep = new PotionFrostStep(
            requireAvailable("Frost Step", "frostStepPotionId", GameplayConfig.frostStepPotionId));
        muffle = new PotionSynchronizedMagic(
            requireAvailable("Muffle", "mufflePotionId", GameplayConfig.mufflePotionId),
            false,
            0x4464d9,
            "muffle");
        ward = new PotionSynchronizedMagic(
            requireAvailable("Ward", "wardPotionId", GameplayConfig.wardPotionId),
            false,
            0xc991d0,
            "ward");
        empowerment = new PotionSynchronizedMagic(
            requireAvailable("Empowerment", "empowermentPotionId", GameplayConfig.empowermentPotionId),
            false,
            0x8066bf,
            "empowerment");
        markOfSacrifice = new PotionSynchronizedMagic(
            requireAvailable("Mark of Sacrifice", "markOfSacrificePotionId", GameplayConfig.markOfSacrificePotionId),
            true,
            0xf4bcd5,
            "mark_of_sacrifice");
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
        ironflesh = new PotionIronflesh(
            requireAvailable("Ironflesh", "ironfleshPotionId", GameplayConfig.ironfleshPotionId));
        transience = new PotionSynchronizedMagic(
            requireAvailable("Transience", "transiencePotionId", GameplayConfig.transiencePotionId),
            false,
            0,
            "transience");
        arcaneJammer = new PotionSynchronizedMagic(
            requireAvailable("Arcane Jammer", "arcaneJammerPotionId", GameplayConfig.arcaneJammerPotionId),
            true,
            0xb84c93,
            "arcane_jammer");
        diamondflesh = new PotionDiamondflesh(
            requireAvailable("Diamondflesh", "diamondfleshPotionId", GameplayConfig.diamondfleshPotionId));
        fontOfMana = new PotionSynchronizedMagic(
            requireAvailable("Font of Mana", "fontOfManaPotionId", GameplayConfig.fontOfManaPotionId),
            false,
            0xffe5bb,
            "font_of_mana");
    }

    private static int requireAvailable(String effectName, String configField, int id) {
        if (id < 0 || id >= Potion.potionTypes.length) {
            throw new IllegalStateException(
                effectName + " potion ID "
                    + id
                    + " is outside the available 0-"
                    + (Potion.potionTypes.length - 1)
                    + " range; change "
                    + configField
                    + " in the Uralte Zauber gameplay config, or install a potion ID extender such as EndlessIDs");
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
