package org.fentanylsolutions.uraltezauber.api.workbench;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeData;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeRegistry;
import org.fentanylsolutions.uraltezauber.api.workbench.WandSpecialUpgradeResult.Status;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/**
 * Atomic application rules for registered special wand upgrades.
 */
public final class WandSpecialUpgrades {

    public static WandSpecialUpgradeResult apply(EntityPlayer player, ItemStack wandStack, ItemStack upgradeStack) {
        if (wandStack == null || !(wandStack.getItem() instanceof WandItem wand)) {
            return WandSpecialUpgradeResult.failure(Status.INVALID_WAND);
        }
        if (upgradeStack == null || upgradeStack.stackSize <= 0
            || !(upgradeStack.getItem() instanceof WandUpgradeItem upgrade)) {
            return WandSpecialUpgradeResult.failure(Status.INVALID_UPGRADE);
        }
        ResourceLocation upgradeId = upgrade.getWandUpgradeId(upgradeStack);
        if (!WandUpgradeRegistry.contains(upgradeId)) {
            return WandSpecialUpgradeResult.failure(Status.UNREGISTERED_UPGRADE);
        }
        if (!upgrade.canApplyTo(upgradeStack, wandStack, wand)) {
            return WandSpecialUpgradeResult.failure(Status.INCOMPATIBLE);
        }

        int totalLevel = WandUpgradeData.getTotalLevel(wandStack);
        if (totalLevel >= totalLimit(wandStack, wand)) {
            return WandSpecialUpgradeResult.failure(Status.TOTAL_LIMIT_REACHED);
        }
        int currentLevel = WandUpgradeData.getLevel(wandStack, upgradeId);
        if (currentLevel >= GameplayConfig.maximumWandUpgradeLevel) {
            return WandSpecialUpgradeResult.failure(Status.TYPE_LIMIT_REACHED);
        }

        int oldCapacity = wand.getManaCapacity(wandStack);
        int oldSlots = wand.getSpellSlotCount(wandStack);
        int oldMana = WandData.getMana(wandStack, oldCapacity);
        ItemStack upgradedWand = wandStack.copy();
        upgradedWand.stackSize = 1;
        int newLevel = WandUpgradeData.increment(upgradedWand, upgradeId);
        upgrade.onApplied(player, upgradeStack, upgradedWand, newLevel);

        if (!(upgradedWand.getItem() instanceof WandItem upgradedItem)) {
            return WandSpecialUpgradeResult.failure(Status.INVALID_RESULT);
        }
        int newCapacity = upgradedItem.getManaCapacity(upgradedWand);
        int newSlots = upgradedItem.getSpellSlotCount(upgradedWand);
        if (newCapacity <= 0 || newSlots < oldSlots) {
            return WandSpecialUpgradeResult.failure(Status.INVALID_RESULT);
        }
        WandData.setMana(upgradedWand, newCapacity, newSlots, Math.min(oldMana, newCapacity));

        upgradeStack.stackSize--;
        return WandSpecialUpgradeResult.success(upgradedWand, upgradeId, newLevel);
    }

    public static int totalLimit(ItemStack wandStack, WandItem wand) {
        int tierLimit = switch (wand.getTier(wandStack)) {
            case NOVICE -> GameplayConfig.noviceWandUpgradeLimit;
            case APPRENTICE -> GameplayConfig.apprenticeWandUpgradeLimit;
            case ADVANCED -> GameplayConfig.advancedWandUpgradeLimit;
            case MASTER -> GameplayConfig.masterWandUpgradeLimit;
        };
        int neutralBonus = wand.getElement(wandStack) == null ? GameplayConfig.nonElementalWandUpgradeBonus : 0;
        long total = (long) tierLimit + neutralBonus;
        return total >= Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, (int) total);
    }

    private WandSpecialUpgrades() {}
}
