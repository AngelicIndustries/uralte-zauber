package org.fentanylsolutions.uraltezauber.common.compat.hand;

import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Internal extension point implemented by optional offhand integrations. */
public interface PlayerHandAccess {

    ItemStack getItem(EntityPlayer player, CastingHand hand);

    CastingHand getActiveHand(EntityPlayer player);

    CastingHand getPreferredWandHand(EntityPlayer player);

    boolean hasOffhand();

    int getSlot(EntityPlayer player, CastingHand hand);

    void setItem(EntityPlayer player, CastingHand hand, ItemStack stack);

    <T> T withHand(EntityPlayer player, CastingHand hand, Supplier<T> action);
}
