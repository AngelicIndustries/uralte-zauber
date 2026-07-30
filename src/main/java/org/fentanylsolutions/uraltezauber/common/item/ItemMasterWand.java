package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemMasterWand extends ItemWizardWand {

    ItemMasterWand() {
        super("master");
    }

    @Override
    public int getManaCapacity(ItemStack stack) {
        return GameplayConfig.masterWandManaCapacity;
    }

    @Override
    public SpellTier getTier(ItemStack stack) {
        return SpellTier.MASTER;
    }
}
