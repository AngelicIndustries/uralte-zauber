package org.fentanylsolutions.uraltezauber.common.item;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemNoviceWand extends ItemWizardWand {

    ItemNoviceWand() {
        super("novice");
    }

    @Override
    protected int getBaseManaCapacity() {
        return GameplayConfig.noviceWandManaCapacity;
    }

    @Override
    public SpellTier getTier(net.minecraft.item.ItemStack stack) {
        return SpellTier.NOVICE;
    }
}
