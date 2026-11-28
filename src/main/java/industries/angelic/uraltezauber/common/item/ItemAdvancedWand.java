package industries.angelic.uraltezauber.common.item;

import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.config.GameplayConfig;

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
