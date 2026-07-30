package org.fentanylsolutions.uraltezauber.api.workbench;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.BuiltInWandUpgrades;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeData;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class WandTierUpgradesTest {

    private static final int SLOTS = 5;
    private static final ResourceLocation SECOND_SPELL = new ResourceLocation("addon", "second");

    @Test
    public void upgradeCarriesExcessAndPreservesExactWandState() {
        int oldRequirement = GameplayConfig.apprenticeWandProgressionRequirement;
        boolean oldLegacy = GameplayConfig.legacyWandLevelling;
        try {
            GameplayConfig.apprenticeWandProgressionRequirement = 1500;
            GameplayConfig.legacyWandLevelling = false;
            ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
            WandData.setMana(wand, GameplayConfig.noviceWandManaCapacity, SLOTS, 321);
            WandData.setSpell(wand, GameplayConfig.noviceWandManaCapacity, SLOTS, 1, SECOND_SPELL);
            WandData.selectSpell(wand, GameplayConfig.noviceWandManaCapacity, SLOTS, 1);
            WandData.setCooldown(wand, GameplayConfig.noviceWandManaCapacity, SLOTS, 1, 17);
            WandData.setProgression(wand, GameplayConfig.noviceWandManaCapacity, SLOTS, 1625);
            wand.getTagCompound()
                .setString("addon:marker", "preserved");
            ItemStack tome = ModItems.ARCANE_TOME.createStack(SpellTier.APPRENTICE);

            WandTierUpgradeResult result = WandTierUpgrades.upgrade(null, wand, tome);

            assertTrue(result.isSuccess());
            assertSame(
                ModItems.APPRENTICE_WAND,
                result.getUpgradedWand()
                    .getItem());
            assertEquals(0, tome.stackSize);
            assertEquals(125, WandData.getProgression(result.getUpgradedWand()));
            assertEquals(321, WandData.getMana(result.getUpgradedWand(), GameplayConfig.apprenticeWandManaCapacity));
            assertEquals(SECOND_SPELL, WandData.getSelectedSpell(result.getUpgradedWand(), SLOTS));
            assertEquals(17, WandData.getSelectedCooldown(result.getUpgradedWand(), SLOTS));
            assertEquals(
                "preserved",
                result.getUpgradedWand()
                    .getTagCompound()
                    .getString("addon:marker"));
            assertEquals(1625, WandData.getProgression(wand));
        } finally {
            GameplayConfig.apprenticeWandProgressionRequirement = oldRequirement;
            GameplayConfig.legacyWandLevelling = oldLegacy;
        }
    }

    @Test
    public void implicitFullManaDoesNotBecomeFreeManaOnUpgrade() {
        int oldRequirement = GameplayConfig.apprenticeWandProgressionRequirement;
        try {
            GameplayConfig.apprenticeWandProgressionRequirement = 1500;
            ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
            WandData.setProgression(wand, GameplayConfig.noviceWandManaCapacity, SLOTS, 1500);

            WandTierUpgradeResult result = WandTierUpgrades
                .upgrade(null, wand, ModItems.ARCANE_TOME.createStack(SpellTier.APPRENTICE));

            assertTrue(result.isSuccess());
            assertEquals(
                GameplayConfig.noviceWandManaCapacity,
                WandData.getMana(result.getUpgradedWand(), GameplayConfig.apprenticeWandManaCapacity));
            assertEquals(0, WandData.getProgression(result.getUpgradedWand()));
        } finally {
            GameplayConfig.apprenticeWandProgressionRequirement = oldRequirement;
        }
    }

    @Test
    public void elementalTierUpgradePreservesAffinityAndExactState() {
        int oldRequirement = GameplayConfig.apprenticeWandProgressionRequirement;
        try {
            GameplayConfig.apprenticeWandProgressionRequirement = 100;
            ItemStack wand = new ItemStack(ModItems.getWand(SpellTier.NOVICE, SpellElement.FIRE));
            WandItem novice = (WandItem) wand.getItem();
            WandData.setMana(wand, novice.getManaCapacity(wand), SLOTS, 321);
            WandData.setProgression(wand, novice.getManaCapacity(wand), SLOTS, 125);

            WandTierUpgradeResult result = WandTierUpgrades
                .upgrade(null, wand, ModItems.ARCANE_TOME.createStack(SpellTier.APPRENTICE));

            assertTrue(result.isSuccess());
            ItemStack upgraded = result.getUpgradedWand();
            assertSame(ModItems.getWand(SpellTier.APPRENTICE, SpellElement.FIRE), upgraded.getItem());
            WandItem apprentice = (WandItem) upgraded.getItem();
            assertEquals(SpellElement.FIRE, apprentice.getElement(upgraded));
            assertEquals(321, WandData.getMana(upgraded, apprentice.getManaCapacity(upgraded)));
            assertEquals(25, WandData.getProgression(upgraded));
        } finally {
            GameplayConfig.apprenticeWandProgressionRequirement = oldRequirement;
        }
    }

    @Test
    public void tierUpgradePreservesStorageLevelAndUsesTheNewModifiedCapacity() {
        int oldRequirement = GameplayConfig.apprenticeWandProgressionRequirement;
        double oldStorageIncrease = GameplayConfig.storageIncreasePerLevel;
        try {
            GameplayConfig.apprenticeWandProgressionRequirement = 1500;
            GameplayConfig.storageIncreasePerLevel = 0.15;
            ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
            WandUpgradeData.setLevel(wand, BuiltInWandUpgrades.STORAGE, 1);
            WandItem novice = (WandItem) wand.getItem();
            WandData.setMana(wand, novice.getManaCapacity(wand), SLOTS, 400);
            WandData.setProgression(wand, novice.getManaCapacity(wand), SLOTS, 1500);

            WandTierUpgradeResult result = WandTierUpgrades
                .upgrade(null, wand, ModItems.ARCANE_TOME.createStack(SpellTier.APPRENTICE));

            assertTrue(result.isSuccess());
            ItemStack upgraded = result.getUpgradedWand();
            WandItem apprentice = (WandItem) upgraded.getItem();
            assertEquals(1, WandUpgradeData.getLevel(upgraded, BuiltInWandUpgrades.STORAGE));
            assertEquals(1150, apprentice.getManaCapacity(upgraded));
            assertEquals(400, WandData.getMana(upgraded, apprentice.getManaCapacity(upgraded)));
        } finally {
            GameplayConfig.apprenticeWandProgressionRequirement = oldRequirement;
            GameplayConfig.storageIncreasePerLevel = oldStorageIncrease;
        }
    }

    @Test
    public void failuresAreAtomicAndOnlyTheImmediatelyNextTomeWorks() {
        int oldRequirement = GameplayConfig.apprenticeWandProgressionRequirement;
        boolean oldLegacy = GameplayConfig.legacyWandLevelling;
        try {
            GameplayConfig.apprenticeWandProgressionRequirement = 1500;
            GameplayConfig.legacyWandLevelling = false;
            ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
            ItemStack apprenticeTome = ModItems.ARCANE_TOME.createStack(SpellTier.APPRENTICE);

            assertEquals(
                WandTierUpgradeResult.Status.INSUFFICIENT_PROGRESSION,
                WandTierUpgrades.upgrade(null, wand, apprenticeTome)
                    .getStatus());
            assertEquals(1, apprenticeTome.stackSize);
            assertSame(ModItems.NOVICE_WAND, wand.getItem());

            ItemStack advancedTome = ModItems.ARCANE_TOME.createStack(SpellTier.ADVANCED);
            assertEquals(
                WandTierUpgradeResult.Status.WRONG_TIER,
                WandTierUpgrades.upgrade(null, wand, advancedTome)
                    .getStatus());
            assertEquals(1, advancedTome.stackSize);

            assertEquals(
                WandTierUpgradeResult.Status.MAXIMUM_TIER,
                WandTierUpgrades
                    .upgrade(
                        null,
                        new ItemStack(ModItems.MASTER_WAND),
                        ModItems.ARCANE_TOME.createStack(SpellTier.MASTER))
                    .getStatus());
        } finally {
            GameplayConfig.apprenticeWandProgressionRequirement = oldRequirement;
            GameplayConfig.legacyWandLevelling = oldLegacy;
        }
    }

    @Test
    public void legacyLevellingNeedsNoProgressionAndResetsAnyExistingAmount() {
        boolean oldLegacy = GameplayConfig.legacyWandLevelling;
        try {
            GameplayConfig.legacyWandLevelling = true;
            ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
            WandData.setProgression(wand, GameplayConfig.noviceWandManaCapacity, SLOTS, 42);
            ItemStack tome = ModItems.ARCANE_TOME.createStack(SpellTier.APPRENTICE);

            WandTierUpgradeResult result = WandTierUpgrades.upgrade(null, wand, tome);

            assertTrue(result.isSuccess());
            assertEquals(0, WandData.getProgression(result.getUpgradedWand()));
            assertEquals(42, result.getProgressionSpent());
            assertFalse(result.getUpgradedWand() == wand);
        } finally {
            GameplayConfig.legacyWandLevelling = oldLegacy;
        }
    }
}
