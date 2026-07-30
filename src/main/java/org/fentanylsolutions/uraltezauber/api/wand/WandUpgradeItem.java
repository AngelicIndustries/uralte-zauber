package org.fentanylsolutions.uraltezauber.api.wand;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * Item contract for a special wand upgrade accepted by the Arcane Workbench.
 */
public interface WandUpgradeItem {

    /**
     * Returns the registered, stable upgrade ID represented by this stack.
     */
    ResourceLocation getWandUpgradeId(ItemStack stack);

    /**
     * Allows an upgrade item to reject otherwise compatible wands.
     */
    default boolean canApplyTo(ItemStack upgradeStack, ItemStack wandStack, WandItem wand) {
        return true;
    }

    /**
     * Called on the copied wand after its new upgrade level has been stored.
     * Implementations may add their own state but must not consume either
     * stack.
     */
    default void onApplied(EntityPlayer player, ItemStack upgradeStack, ItemStack wandStack, int newLevel) {}
}
