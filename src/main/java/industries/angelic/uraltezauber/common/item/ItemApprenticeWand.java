package industries.angelic.uraltezauber.common.item;

import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.config.GameplayConfig;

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
