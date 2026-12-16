package industries.angelic.uraltezauber.api.wand;

import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.mana.ManaStorageItem;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.workbench.ArcaneWorkbenchItem;

/**
 * Casting contract for wand items supplied by Uralte Zauber or an add-on.
 */
public interface WandItem extends ArcaneWorkbenchItem, ManaStorageItem {

    int FULL_MANA_BAR_COLOR = ManaStorageItem.FULL_MANA_BAR_COLOR;
    int EMPTY_MANA_BAR_COLOR = ManaStorageItem.EMPTY_MANA_BAR_COLOR;

    int getManaCapacity(ItemStack stack);

    @Override
    default int getMana(ItemStack stack) {
        return WandData.getMana(stack, getManaCapacity(stack));
    }

    @Override
    default void setMana(ItemStack stack, int mana) {
        WandData.setMana(stack, getManaCapacity(stack), getSpellSlotCount(stack), mana);
    }

    int getSpellSlotCount(ItemStack stack);

    @Override
    default int getWorkbenchSpellSlotCount(ItemStack stack) {
        // Wands visit the workbench for upgrades. Spellbooks go on the lectern.
        return 0;
    }

    SpellTier getTier(ItemStack stack);

    /**
     * Returns this wand's elemental affinity, or {@code null} for a neutral
     * wand.
     */
    default SpellElement getElement(ItemStack stack) {
        return null;
    }

    /**
     * Creates the empty item stack which should replace this wand when it is
     * upgraded to the supplied tier. Uralte Zauber copies the original NBT and
     * restores its exact mana value after this hook returns.
     *
     * @return a compatible wand of {@code targetTier}, or {@code null} when
     *         this wand has no tier-upgrade path
     */
    default ItemStack createTierUpgradeStack(ItemStack stack, SpellTier targetTier) {
        return null;
    }

    default SpellModifiers getSpellModifiers(ItemStack stack) {
        return SpellModifiers.empty();
    }

    default int getManaBarColor(ItemStack stack) {
        return ManaStorageItem.super.getManaBarColor(stack);
    }

    static int mixManaBarColor(int first, int second, float proportion) {
        return ManaStorageItem.mixManaBarColor(first, second, proportion);
    }
}
