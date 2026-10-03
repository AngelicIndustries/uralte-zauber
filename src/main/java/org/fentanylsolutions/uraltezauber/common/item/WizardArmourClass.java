package org.fentanylsolutions.uraltezauber.common.item;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.config.ArmourConfig;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Implemented equipment classes; protection is in 1.7 head/chest/legs/feet order. */
public enum WizardArmourClass {

    WIZARD("wizard", 15, 15, new int[] { 2, 5, 4, 2 }, "hat", "robe", "leggings", "boots"),
    SAGE("sage", 15, 25, new int[] { 3, 6, 5, 2 }, "hat", "robe", "leggings", "boots"),
    BATTLEMAGE("battlemage", 15, 15, new int[] { 3, 8, 6, 3 }, "helmet", "chestplate", "leggings", "boots"),
    WARLOCK("warlock", 20, 15, new int[] { 2, 5, 4, 2 }, "hood", "robe", "leggings", "boots");

    private static final int[] BASE_CAPACITY = { 11, 16, 15, 13 };
    private final String id;
    private final int capacityMultiplier;
    private final int enchantability;
    private final int[] protection;
    private final String[] pieceNames;

    WizardArmourClass(String id, int capacityMultiplier, int enchantability, int[] protection, String... pieceNames) {
        this.id = id;
        this.capacityMultiplier = capacityMultiplier;
        this.enchantability = enchantability;
        this.protection = protection;
        this.pieceNames = pieceNames;
    }

    public String getId() {
        return id;
    }

    public int getEnchantability() {
        return enchantability;
    }

    public int protection(int slot) {
        return protection[slot];
    }

    public int manaCapacity(int slot) {
        return BASE_CAPACITY[slot] * capacityMultiplier;
    }

    /** A class master switch and a set switch must both allow the requested element. */
    public boolean isEnabled(SpellElement element) {
        if (element == null) element = SpellElement.MAGIC;
        return switch (this) {
            case WIZARD -> ArmourConfig.wizardEnabled && switch (element) {
                    case MAGIC -> ArmourConfig.wizardNeutral;
                    case FIRE -> ArmourConfig.wizardFire;
                    case ICE -> ArmourConfig.wizardIce;
                    case LIGHTNING -> ArmourConfig.wizardLightning;
                    case NECROMANCY -> ArmourConfig.wizardNecromancy;
                    case EARTH -> ArmourConfig.wizardEarth;
                    case SORCERY -> ArmourConfig.wizardSorcery;
                    case HEALING -> ArmourConfig.wizardHealing;
                };
            case SAGE -> ArmourConfig.sageEnabled && switch (element) {
                    case MAGIC -> ArmourConfig.sageNeutral;
                    case FIRE -> ArmourConfig.sageFire;
                    case ICE -> ArmourConfig.sageIce;
                    case LIGHTNING -> ArmourConfig.sageLightning;
                    case NECROMANCY -> ArmourConfig.sageNecromancy;
                    case EARTH -> ArmourConfig.sageEarth;
                    case SORCERY -> ArmourConfig.sageSorcery;
                    case HEALING -> ArmourConfig.sageHealing;
                };
            case BATTLEMAGE -> ArmourConfig.battlemageEnabled && switch (element) {
                    case MAGIC -> ArmourConfig.battlemageNeutral;
                    case FIRE -> ArmourConfig.battlemageFire;
                    case ICE -> ArmourConfig.battlemageIce;
                    case LIGHTNING -> ArmourConfig.battlemageLightning;
                    case NECROMANCY -> ArmourConfig.battlemageNecromancy;
                    case EARTH -> ArmourConfig.battlemageEarth;
                    case SORCERY -> ArmourConfig.battlemageSorcery;
                    case HEALING -> ArmourConfig.battlemageHealing;
                };
            case WARLOCK -> ArmourConfig.warlockEnabled && switch (element) {
                    case MAGIC -> ArmourConfig.warlockNeutral;
                    case FIRE -> ArmourConfig.warlockFire;
                    case ICE -> ArmourConfig.warlockIce;
                    case LIGHTNING -> ArmourConfig.warlockLightning;
                    case NECROMANCY -> ArmourConfig.warlockNecromancy;
                    case EARTH -> ArmourConfig.warlockEarth;
                    case SORCERY -> ArmourConfig.warlockSorcery;
                    case HEALING -> ArmourConfig.warlockHealing;
                };
        };
    }

    public boolean usesRobeModel() {
        return this == BATTLEMAGE || this == WARLOCK;
    }

    public String pieceName(int slot) {
        return pieceNames[slot];
    }

    public double costReduction() {
        return switch (this) {
            case WIZARD -> GameplayConfig.wizardArmourCostReduction;
            case SAGE -> GameplayConfig.sageArmourCostReduction;
            case BATTLEMAGE -> GameplayConfig.battlemageArmourCostReduction;
            case WARLOCK -> GameplayConfig.warlockArmourCostReduction;
        };
    }

    public double cooldownReduction() {
        return switch (this) {
            case BATTLEMAGE -> GameplayConfig.battlemageArmourCooldownReduction;
            case WARLOCK -> GameplayConfig.warlockArmourCooldownReduction;
            default -> 0;
        };
    }

    public ItemArmourUpgrade upgradeItem() {
        return switch (this) {
            case WIZARD -> null;
            case SAGE -> ModItems.RESPLENDENT_THREAD;
            case BATTLEMAGE -> ModItems.CRYSTAL_SILVER_PLATING;
            case WARLOCK -> ModItems.ETHEREAL_CRYSTALWEAVE;
        };
    }
}
