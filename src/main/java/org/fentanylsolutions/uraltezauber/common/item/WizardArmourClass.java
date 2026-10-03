package org.fentanylsolutions.uraltezauber.common.item;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Implemented equipment classes; protection is in 1.7 head/chest/legs/feet order. */
public enum WizardArmourClass {

    WIZARD("wizard", 15, new int[] { 2, 5, 4, 2 }),
    SAGE("sage", 25, new int[] { 3, 6, 5, 2 });

    private final String id;
    private final int enchantability;
    private final int[] protection;

    WizardArmourClass(String id, int enchantability, int[] protection) {
        this.id = id;
        this.enchantability = enchantability;
        this.protection = protection;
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

    public double costReduction() {
        return this == SAGE ? GameplayConfig.sageArmourCostReduction : GameplayConfig.wizardArmourCostReduction;
    }
}
