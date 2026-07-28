package org.fentanylsolutions.uraltezauber.common.wand;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;

public final class WandSelection {

    public static boolean cycleHeldWand(EntityPlayerMP player, int direction) {
        ItemStack stack = player.getHeldItem();
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            return false;
        }
        int capacity = wand.getManaCapacity(stack);
        int slotCount = wand.getSpellSlotCount(stack);
        if (!WandData.cycleSelectedSpell(stack, capacity, slotCount, direction)) {
            return false;
        }
        syncHeldItem(player);
        ResourceLocation selectedSpell = WandData.getSelectedSpell(stack, slotCount);
        player.addChatMessage(new ChatComponentTranslation("message.uraltezauber.wand.selected", selectedSpell));
        return true;
    }

    public static void syncHeldItem(EntityPlayerMP player) {
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
    }

    private WandSelection() {}
}
