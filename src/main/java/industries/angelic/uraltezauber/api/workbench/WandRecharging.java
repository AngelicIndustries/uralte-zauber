package industries.angelic.uraltezauber.api.workbench;

import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.mana.ManaRecharging;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.api.workbench.WandRechargeResult.Status;

/**
 * Server-authoritative, reusable wand recharging rules.
 */
public final class WandRecharging {

    public static WandRechargeResult recharge(ItemStack wandStack, ItemStack sourceStack) {
        if (wandStack == null || !(wandStack.getItem() instanceof WandItem wand)) {
            return WandRechargeResult.failure(Status.INVALID_WAND);
        }
        int capacity = wand.getManaCapacity(wandStack);
        int spellSlots = wand.getSpellSlotCount(wandStack);
        if (capacity <= 0 || spellSlots <= 0) {
            return WandRechargeResult.failure(Status.INVALID_WAND);
        }
        return ManaRecharging.recharge(wandStack, sourceStack);
    }

    private WandRecharging() {}
}
