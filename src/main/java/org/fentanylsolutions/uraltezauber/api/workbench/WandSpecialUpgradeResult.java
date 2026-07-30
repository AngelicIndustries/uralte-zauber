package org.fentanylsolutions.uraltezauber.api.workbench;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public final class WandSpecialUpgradeResult {

    public enum Status {
        SUCCESS,
        INVALID_WAND,
        INVALID_UPGRADE,
        UNREGISTERED_UPGRADE,
        INCOMPATIBLE,
        TOTAL_LIMIT_REACHED,
        TYPE_LIMIT_REACHED,
        INVALID_RESULT,
        WRONG_SIDE,
        ACCESS_DENIED
    }

    private final Status status;
    private final ItemStack upgradedWand;
    private final ResourceLocation upgradeId;
    private final int newLevel;

    private WandSpecialUpgradeResult(Status status, ItemStack upgradedWand, ResourceLocation upgradeId, int newLevel) {
        this.status = status;
        this.upgradedWand = upgradedWand;
        this.upgradeId = upgradeId;
        this.newLevel = newLevel;
    }

    public static WandSpecialUpgradeResult success(ItemStack upgradedWand, ResourceLocation upgradeId, int newLevel) {
        return new WandSpecialUpgradeResult(Status.SUCCESS, upgradedWand, upgradeId, newLevel);
    }

    public static WandSpecialUpgradeResult failure(Status status) {
        if (status == Status.SUCCESS) {
            throw new IllegalArgumentException("A failure result cannot use SUCCESS");
        }
        return new WandSpecialUpgradeResult(status, null, null, 0);
    }

    public Status getStatus() {
        return status;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    public ItemStack getUpgradedWand() {
        return upgradedWand;
    }

    public ResourceLocation getUpgradeId() {
        return upgradeId;
    }

    public int getNewLevel() {
        return newLevel;
    }
}
