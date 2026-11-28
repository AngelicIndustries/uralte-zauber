package industries.angelic.uraltezauber.common.wand;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;

public final class WandSelection {

    public static boolean cycleHeldWand(EntityPlayerMP player, CastingHand hand, int direction) {
        if (industries.angelic.uraltezauber.common.spell.Possession.active(player)) return false;
        ItemStack stack = PlayerHandCompat.getItem(player, hand);
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            return false;
        }
        int capacity = wand.getManaCapacity(stack);
        int slotCount = wand.getSpellSlotCount(stack);
        if (!WandData.cycleSelectedSpell(stack, capacity, slotCount, direction)) {
            return false;
        }
        syncHeldItem(player);
        return true;
    }

    public static void syncHeldItem(EntityPlayerMP player) {
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
    }

    private WandSelection() {}
}
