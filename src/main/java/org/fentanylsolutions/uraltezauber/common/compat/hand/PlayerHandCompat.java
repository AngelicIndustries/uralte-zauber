package org.fentanylsolutions.uraltezauber.common.compat.hand;

import java.util.Objects;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.wand.WandItem;

/**
 * Stable hand abstraction used by common code without linking optional offhand
 * APIs when they are absent.
 */
public final class PlayerHandCompat {

    private static PlayerHandAccess access = new VanillaPlayerHandAccess();

    public static void install(PlayerHandAccess replacement) {
        access = Objects.requireNonNull(replacement, "replacement");
    }

    public static ItemStack getItem(EntityPlayer player, CastingHand hand) {
        return access.getItem(player, hand);
    }

    public static CastingHand getActiveHand(EntityPlayer player) {
        return access.getActiveHand(player);
    }

    public static CastingHand findHand(EntityPlayer player, ItemStack stack) {
        if (stack == null) {
            return getActiveHand(player);
        }
        if (getItem(player, CastingHand.MAIN_HAND) == stack) {
            return CastingHand.MAIN_HAND;
        }
        if (getItem(player, CastingHand.OFF_HAND) == stack) {
            return CastingHand.OFF_HAND;
        }
        return getActiveHand(player);
    }

    public static CastingHand getPreferredWandHand(EntityPlayer player) {
        return access.getPreferredWandHand(player);
    }

    public static ItemStack getPreferredWand(EntityPlayer player) {
        CastingHand hand = getPreferredWandHand(player);
        return hand == null ? null : getItem(player, hand);
    }

    public static int getSlot(EntityPlayer player, CastingHand hand) {
        return access.getSlot(player, hand);
    }

    public static boolean hasOffhand() {
        return access.hasOffhand();
    }

    public static ItemStack markClientInteraction(ItemStack stack, boolean clientSide) {
        return clientSide && hasOffhand() && stack != null ? stack.copy() : stack;
    }

    public static void setItem(EntityPlayer player, CastingHand hand, ItemStack stack) {
        access.setItem(player, hand, stack);
    }

    public static boolean isHeld(EntityPlayer player, ItemStack stack) {
        return stack != null
            && (getItem(player, CastingHand.MAIN_HAND) == stack || getItem(player, CastingHand.OFF_HAND) == stack);
    }

    public static <T> T withHand(EntityPlayer player, CastingHand hand, Supplier<T> action) {
        return access.withHand(player, hand, action);
    }

    private static final class VanillaPlayerHandAccess implements PlayerHandAccess {

        @Override
        public ItemStack getItem(EntityPlayer player, CastingHand hand) {
            return hand == CastingHand.MAIN_HAND ? player.getHeldItem() : null;
        }

        @Override
        public CastingHand getActiveHand(EntityPlayer player) {
            return CastingHand.MAIN_HAND;
        }

        @Override
        public CastingHand getPreferredWandHand(EntityPlayer player) {
            ItemStack stack = getItem(player, CastingHand.MAIN_HAND);
            return stack != null && stack.getItem() instanceof WandItem ? CastingHand.MAIN_HAND : null;
        }

        @Override
        public boolean hasOffhand() {
            return false;
        }

        @Override
        public int getSlot(EntityPlayer player, CastingHand hand) {
            return hand == CastingHand.MAIN_HAND ? player.inventory.currentItem : -1;
        }

        @Override
        public void setItem(EntityPlayer player, CastingHand hand, ItemStack stack) {
            if (hand == CastingHand.MAIN_HAND) {
                player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
            }
        }

        @Override
        public <T> T withHand(EntityPlayer player, CastingHand hand, Supplier<T> action) {
            return action.get();
        }
    }

    private PlayerHandCompat() {}
}
