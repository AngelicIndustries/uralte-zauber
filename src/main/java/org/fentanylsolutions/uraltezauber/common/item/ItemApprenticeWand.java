package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemApprenticeWand extends ItemWizardWand {

    ItemApprenticeWand() {
        super("apprentice");
    }

    @Override
    public int getManaCapacity(ItemStack stack) {
        return GameplayConfig.apprenticeWandManaCapacity;
    }

    @Override
    public SpellTier getTier(ItemStack stack) {
        return SpellTier.APPRENTICE;
    }
}
