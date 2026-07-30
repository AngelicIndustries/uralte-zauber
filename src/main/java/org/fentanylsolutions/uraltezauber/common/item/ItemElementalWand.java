package org.fentanylsolutions.uraltezauber.common.item;

import java.util.Objects;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

final class ItemElementalWand extends ItemWizardWand {

    private final SpellTier tier;

    ItemElementalWand(SpellTier tier, SpellElement element) {
        super(itemName(tier, element), requireElement(element));
        this.tier = Objects.requireNonNull(tier, "tier");
    }

    @Override
    protected int getBaseManaCapacity() {
        return switch (tier) {
            case NOVICE -> GameplayConfig.noviceWandManaCapacity;
            case APPRENTICE -> GameplayConfig.apprenticeWandManaCapacity;
            case ADVANCED -> GameplayConfig.advancedWandManaCapacity;
            case MASTER -> GameplayConfig.masterWandManaCapacity;
        };
    }

    @Override
    public SpellTier getTier(ItemStack stack) {
        return tier;
    }

    private static String itemName(SpellTier tier, SpellElement element) {
        return Objects.requireNonNull(tier, "tier")
            .getSerializedName() + "_"
            + requireElement(element).getSerializedName();
    }

    private static SpellElement requireElement(SpellElement element) {
        if (element == null || element == SpellElement.MAGIC) {
            throw new IllegalArgumentException("Elemental wands require one of the seven specialised elements");
        }
        return element;
    }
}
