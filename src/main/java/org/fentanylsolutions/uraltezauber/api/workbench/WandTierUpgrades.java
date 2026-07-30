package org.fentanylsolutions.uraltezauber.api.workbench;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.workbench.WandTierUpgradeResult.Status;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.wand.WandProgression;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/**
 * Atomic tier-upgrade rules shared by the Arcane Workbench and add-ons.
 */
public final class WandTierUpgrades {

    public static WandTierUpgradeResult upgrade(EntityPlayer player, ItemStack wandStack, ItemStack tomeStack) {
        if (wandStack == null || !(wandStack.getItem() instanceof WandItem wand)) {
            return WandTierUpgradeResult.failure(Status.INVALID_WAND);
        }
        if (tomeStack == null || tomeStack.stackSize <= 0 || !(tomeStack.getItem() instanceof ArcaneTomeItem tome)) {
            return WandTierUpgradeResult.failure(Status.INVALID_TOME);
        }
        SpellTier currentTier = wand.getTier(wandStack);
        SpellTier nextTier = WandProgression.nextTier(currentTier);
        if (nextTier == null) {
            return WandTierUpgradeResult.failure(Status.MAXIMUM_TIER);
        }
        SpellTier targetTier = tome.getTargetTier(tomeStack);
        if (targetTier == null) {
            return WandTierUpgradeResult.failure(Status.INVALID_TOME);
        }
        if (targetTier != nextTier) {
            return WandTierUpgradeResult.failure(Status.WRONG_TIER);
        }

        int progression = WandData.getProgression(wandStack);
        int requirement = WandProgression.requirementFor(targetTier);
        boolean creative = player != null && player.capabilities.isCreativeMode;
        if (!GameplayConfig.legacyWandLevelling && !creative && progression < requirement) {
            return WandTierUpgradeResult.failure(Status.INSUFFICIENT_PROGRESSION);
        }

        ItemStack upgraded = wand.createTierUpgradeStack(wandStack, targetTier);
        if (upgraded == null || upgraded.stackSize <= 0) {
            return WandTierUpgradeResult.failure(Status.NO_UPGRADE_PATH);
        }
        if (!(upgraded.getItem() instanceof WandItem upgradedWand) || upgradedWand.getTier(upgraded) != targetTier
            || upgradedWand.getManaCapacity(upgraded) <= 0
            || upgradedWand.getSpellSlotCount(upgraded) <= 0) {
            return WandTierUpgradeResult.failure(Status.INVALID_UPGRADE_RESULT);
        }

        int currentMana = WandData.getMana(wandStack, wand.getManaCapacity(wandStack));
        NBTTagCompound originalTag = wandStack.getTagCompound();
        upgraded.stackSize = 1;
        upgraded.setTagCompound(originalTag == null ? null : (NBTTagCompound) originalTag.copy());
        int remainingProgression = GameplayConfig.legacyWandLevelling ? 0 : Math.max(0, progression - requirement);
        int upgradedCapacity = upgradedWand.getManaCapacity(upgraded);
        int upgradedSlots = upgradedWand.getSpellSlotCount(upgraded);
        WandData.setProgression(upgraded, upgradedCapacity, upgradedSlots, remainingProgression);
        WandData.setMana(upgraded, upgradedCapacity, upgradedSlots, Math.min(currentMana, upgradedCapacity));

        tomeStack.stackSize--;
        if (player != null) {
            PlayerSpellData.getOrCreate(player)
                .markTierReached(targetTier);
        }
        return WandTierUpgradeResult.success(
            upgraded,
            targetTier,
            GameplayConfig.legacyWandLevelling ? progression : Math.min(progression, requirement));
    }

    private WandTierUpgrades() {}
}
