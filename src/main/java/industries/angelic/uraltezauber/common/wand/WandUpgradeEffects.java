package industries.angelic.uraltezauber.common.wand;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.wand.BuiltInWandUpgrades;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.api.wand.WandUpgradeData;
import industries.angelic.uraltezauber.config.GameplayConfig;

public final class WandUpgradeEffects {

    public static boolean tickCondenser(World world, ItemStack stack) {
        if (world == null || world.isRemote
            || stack == null
            || !(stack.getItem() instanceof WandItem wand)
            || GameplayConfig.condenserTickInterval <= 0
            || world.getTotalWorldTime() % GameplayConfig.condenserTickInterval != 0) {
            return false;
        }
        int level = WandUpgradeData.getLevel(stack, BuiltInWandUpgrades.CONDENSER);
        int amount = (int) (level * GameplayConfig.condenserAmountMultiplier);
        if (amount <= 0) {
            return false;
        }
        int capacity = wand.getManaCapacity(stack);
        int mana = WandData.getMana(stack, capacity);
        if (mana >= capacity) {
            return false;
        }
        WandData.setMana(stack, capacity, wand.getSpellSlotCount(stack), Math.min(capacity, mana + amount));
        return true;
    }

    private WandUpgradeEffects() {}
}
