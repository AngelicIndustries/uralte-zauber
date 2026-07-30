package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemAdvancedWand extends ItemWizardWand {

    ItemAdvancedWand() {
        super("advanced");
    }

    @Override
    public int getManaCapacity(ItemStack stack) {
        return GameplayConfig.advancedWandManaCapacity;
    }

    @Override
    public SpellTier getTier(ItemStack stack) {
        return SpellTier.ADVANCED;
    }
}
