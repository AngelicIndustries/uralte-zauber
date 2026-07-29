package org.fentanylsolutions.uraltezauber.api.spellbook;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellContainerItem;

/**
 * Contract for spell books supplied by Uralte Zauber or an add-on.
 */
public interface SpellBookItem extends SpellContainerItem {

    /**
     * Returns the stable spell ID contained in the given stack, or {@code null}
     * when the stack does not contain a valid spell.
     */
    ResourceLocation getSpellId(ItemStack stack);
}
