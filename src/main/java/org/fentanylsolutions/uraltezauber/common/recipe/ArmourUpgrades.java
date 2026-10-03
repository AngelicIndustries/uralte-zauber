package org.fentanylsolutions.uraltezauber.common.recipe;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.common.item.ItemArmourUpgrade;
import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.item.WizardArmourClass;

/** Class-upgrade rules shared by the server workbench and read-only recipe previews. */
public final class ArmourUpgrades {

    /**
     * Consume exactly one upgrade only after a complete output has been constructed. Server callers validate access.
     */
    public static ItemStack apply(ItemStack input, ItemStack ingredient) {
        ItemStack result = preview(input, ingredient);
        if (result != null) ingredient.stackSize--;
        return result;
    }

    public static ItemStack preview(ItemStack input, ItemStack ingredient) {
        if (input == null || input.stackSize != 1
            || !(input.getItem() instanceof ItemWizardArmour armour)
            || armour.getArmourClass() != WizardArmourClass.WIZARD
            || ingredient == null
            || ingredient.stackSize <= 0
            || !(ingredient.getItem() instanceof ItemArmourUpgrade upgrade)
            || upgrade.getTargetClass() == WizardArmourClass.WIZARD) return null;
        ItemWizardArmour target = ModItems
            .getWizardArmour(upgrade.getTargetClass(), armour.armorType, armour.getElement());
        if (!target.isEnabled()) return null;
        ItemStack result = new ItemStack(target);
        if (input.hasTagCompound()) result.setTagCompound(
            (NBTTagCompound) input.getTagCompound()
                .copy());
        target.setMana(result, armour.getMana(input));
        return result;
    }

    private ArmourUpgrades() {}
}
