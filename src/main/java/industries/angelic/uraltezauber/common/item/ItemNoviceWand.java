package industries.angelic.uraltezauber.common.item;

import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.config.GameplayConfig;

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
