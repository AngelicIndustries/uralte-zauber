package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemNoviceWand extends ItemWizardWand {

    ItemNoviceWand() {
        super("novice");
    }

    @Override
    public int getManaCapacity(ItemStack stack) {
        return GameplayConfig.noviceWandManaCapacity;
    }

    @Override
    public SpellTier getTier(ItemStack stack) {
        return SpellTier.NOVICE;
    }
}
