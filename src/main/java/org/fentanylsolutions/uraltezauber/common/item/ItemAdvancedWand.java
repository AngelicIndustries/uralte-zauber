package org.fentanylsolutions.uraltezauber.common.item;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemAdvancedWand extends ItemWizardWand {

    ItemAdvancedWand() {
        super("advanced");
    }

    @Override
    protected int getBaseManaCapacity() {
        return GameplayConfig.advancedWandManaCapacity;
    }

    @Override
    public SpellTier getTier(net.minecraft.item.ItemStack stack) {
        return SpellTier.ADVANCED;
    }
}
