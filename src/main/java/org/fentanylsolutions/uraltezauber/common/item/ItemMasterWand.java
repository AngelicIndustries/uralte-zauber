package org.fentanylsolutions.uraltezauber.common.item;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemMasterWand extends ItemWizardWand {

    ItemMasterWand() {
        super("master");
    }

    @Override
    protected int getBaseManaCapacity() {
        return GameplayConfig.masterWandManaCapacity;
    }

    @Override
    public SpellTier getTier(net.minecraft.item.ItemStack stack) {
        return SpellTier.MASTER;
    }
}
