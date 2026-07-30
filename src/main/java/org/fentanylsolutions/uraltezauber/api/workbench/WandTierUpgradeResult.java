package org.fentanylsolutions.uraltezauber.api.workbench;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;

public final class WandTierUpgradeResult {

    public enum Status {

        SUCCESS,
        INVALID_WAND,
        INVALID_TOME,
        MAXIMUM_TIER,
        WRONG_TIER,
        INSUFFICIENT_PROGRESSION,
        NO_UPGRADE_PATH,
        INVALID_UPGRADE_RESULT,
        WRONG_SIDE,
        ACCESS_DENIED
    }

    private final Status status;
    private final ItemStack upgradedWand;
    private final SpellTier targetTier;
    private final int progressionSpent;

    private WandTierUpgradeResult(Status status, ItemStack upgradedWand, SpellTier targetTier, int progressionSpent) {
        this.status = status;
        this.upgradedWand = upgradedWand;
        this.targetTier = targetTier;
        this.progressionSpent = progressionSpent;
    }

    public static WandTierUpgradeResult success(ItemStack upgradedWand, SpellTier targetTier, int progressionSpent) {
        if (upgradedWand == null || targetTier == null || progressionSpent < 0) {
            throw new IllegalArgumentException("A successful tier upgrade requires a wand, tier, and progression");
        }
        return new WandTierUpgradeResult(Status.SUCCESS, upgradedWand, targetTier, progressionSpent);
    }

    public static WandTierUpgradeResult failure(Status status) {
        if (status == Status.SUCCESS) {
            throw new IllegalArgumentException("A failure result requires a failure status");
        }
        return new WandTierUpgradeResult(status, null, null, 0);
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

    public SpellTier getTargetTier() {
        return targetTier;
    }

    public int getProgressionSpent() {
        return progressionSpent;
    }
}
