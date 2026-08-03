package org.fentanylsolutions.uraltezauber.compat.backhand;

import java.lang.reflect.Field;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandAccess;

import xonin.backhand.api.core.BackhandUtils;
import xonin.backhand.api.core.EnumHand;

/** Backhand implementation kept out of common class-loading paths. */
public final class BackhandPlayerHandAccess implements PlayerHandAccess {

    private final ThreadLocal<Integer> mainHandSlot = new ThreadLocal<>();
    private final Field mainHandSlotField = findMainHandSlotField();

    @Override
    public ItemStack getItem(EntityPlayer player, CastingHand hand) {
        return (hand == CastingHand.MAIN_HAND ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND).getItem(player);
    }

    @Override
    public CastingHand getActiveHand(EntityPlayer player) {
        return BackhandUtils.isUsingOffhand(player) ? CastingHand.OFF_HAND : CastingHand.MAIN_HAND;
    }

    @Override
    public CastingHand getPreferredWandHand(EntityPlayer player) {
        ItemStack mainHand = getItem(player, CastingHand.MAIN_HAND);
        if (mainHand != null && mainHand.getItem() instanceof WandItem) {
            return CastingHand.MAIN_HAND;
        }
        ItemStack offhand = getItem(player, CastingHand.OFF_HAND);
        return offhand != null && offhand.getItem() instanceof WandItem ? CastingHand.OFF_HAND : null;
    }

    @Override
    public boolean hasOffhand() {
        return true;
    }

    @Override
    public int getSlot(EntityPlayer player, CastingHand hand) {
        if (hand == CastingHand.OFF_HAND) {
            return BackhandUtils.getOffhandSlot(player);
        }
        if (!BackhandUtils.isUsingOffhand(player)) {
            return player.inventory.currentItem;
        }
        Integer captured = mainHandSlot.get();
        if (captured != null) {
            return captured;
        }
        int recorded = getRecordedMainHandSlot(player);
        if (recorded >= 0) {
            return recorded;
        }
        ItemStack mainHand = EnumHand.MAIN_HAND.getItem(player);
        if (mainHand != null) {
            for (int slot = 0; slot < 9; slot++) {
                if (player.inventory.mainInventory[slot] == mainHand) {
                    return slot;
                }
            }
        }
        return -1;
    }

    @Override
    public void setItem(EntityPlayer player, CastingHand hand, ItemStack stack) {
        if (hand == CastingHand.OFF_HAND) {
            BackhandUtils.setPlayerOffhandItem(player, stack);
            return;
        }
        int slot = getSlot(player, hand);
        if (slot >= 0) {
            player.inventory.setInventorySlotContents(slot, stack);
        }
    }

    @Override
    public <T> T withHand(EntityPlayer player, CastingHand hand, Supplier<T> action) {
        boolean usingOffhand = BackhandUtils.isUsingOffhand(player);
        if (hand == CastingHand.OFF_HAND && !usingOffhand) {
            Integer previous = mainHandSlot.get();
            mainHandSlot.set(player.inventory.currentItem);
            Object[] result = new Object[1];
            try {
                BackhandUtils.useOffhandItem(player, false, () -> result[0] = action.get());
                @SuppressWarnings("unchecked")
                T typedResult = (T) result[0];
                return typedResult;
            } finally {
                if (previous == null) {
                    mainHandSlot.remove();
                } else {
                    mainHandSlot.set(previous);
                }
            }
        }
        if (hand == CastingHand.MAIN_HAND && usingOffhand) {
            int offhandSlot = player.inventory.currentItem;
            int slot = getSlot(player, CastingHand.MAIN_HAND);
            if (slot < 0) {
                return action.get();
            }
            player.inventory.currentItem = slot;
            try {
                return action.get();
            } finally {
                player.inventory.currentItem = offhandSlot;
            }
        }
        return action.get();
    }

    private int getRecordedMainHandSlot(EntityPlayer player) {
        if (mainHandSlotField == null) {
            return -1;
        }
        try {
            int slot = mainHandSlotField.getInt(player);
            return slot >= 0 && slot < 9 ? slot : -1;
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Unable to read Backhand's selected main-hand slot", exception);
        }
    }

    private static Field findMainHandSlotField() {
        try {
            Field field = EntityPlayer.class.getDeclaredField("backhand$mainhandSlot");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException ignored) {
            for (Field field : EntityPlayer.class.getDeclaredFields()) {
                if (field.getType() == Integer.TYPE && field.getName()
                    .toLowerCase(java.util.Locale.ROOT)
                    .contains("mainhandslot")) {
                    field.setAccessible(true);
                    return field;
                }
            }
            UralteZauber.LOG.warn(
                "Backhand does not expose its selected main-hand slot; conjured items cannot target an empty main hand exactly");
            return null;
        }
    }
}
