package org.fentanylsolutions.uraltezauber.common.item;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Implemented equipment classes; protection is in 1.7 head/chest/legs/feet order. */
public enum WizardArmourClass {

    WIZARD("wizard", 15, new int[] { 2, 5, 4, 2 }, "hat", "robe", "leggings", "boots"),
    SAGE("sage", 25, new int[] { 3, 6, 5, 2 }, "hat", "robe", "leggings", "boots"),
    BATTLEMAGE("battlemage", 15, new int[] { 3, 8, 6, 3 }, "helmet", "chestplate", "leggings", "boots");

    private final String id;
    private final int enchantability;
    private final int[] protection;
    private final String[] pieceNames;

    WizardArmourClass(String id, int enchantability, int[] protection, String... pieceNames) {
        this.id = id;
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

    public String pieceName(int slot) {
        return pieceNames[slot];
    }

    public double costReduction() {
        return switch (this) {
            case WIZARD -> GameplayConfig.wizardArmourCostReduction;
            case SAGE -> GameplayConfig.sageArmourCostReduction;
            case BATTLEMAGE -> GameplayConfig.battlemageArmourCostReduction;
        };
    }

    public double cooldownReduction() {
        return this == BATTLEMAGE ? GameplayConfig.battlemageArmourCooldownReduction : 0;
    }

    public ItemArmourUpgrade upgradeItem() {
        return switch (this) {
            case WIZARD -> null;
            case SAGE -> ModItems.RESPLENDENT_THREAD;
            case BATTLEMAGE -> ModItems.CRYSTAL_SILVER_PLATING;
        };
    }
}
