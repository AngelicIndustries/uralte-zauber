package industries.angelic.uraltezauber.common.item;

import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.config.GameplayConfig;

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
