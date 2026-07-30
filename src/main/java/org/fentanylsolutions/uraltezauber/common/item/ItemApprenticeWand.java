package org.fentanylsolutions.uraltezauber.common.item;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemApprenticeWand extends ItemWizardWand {

    ItemApprenticeWand() {
        super("apprentice");
    }

    @Override
    protected int getBaseManaCapacity() {
        return GameplayConfig.apprenticeWandManaCapacity;
    }

    @Override
    public SpellTier getTier(net.minecraft.item.ItemStack stack) {
        return SpellTier.APPRENTICE;
    }
}
