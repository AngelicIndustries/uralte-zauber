package org.fentanylsolutions.uraltezauber.api.spell;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * An item stack which contains one stable spell ID.
 *
 * <p>
 * This shared contract lets discovery mechanics work with books, scrolls, and
 * add-on items without depending on their concrete classes.
 * </p>
 */
public interface SpellContainerItem {

    /**
     * Returns the spell stored in the stack, or {@code null} when its data is
     * absent or malformed.
     */
    ResourceLocation getSpellId(ItemStack stack);
}
