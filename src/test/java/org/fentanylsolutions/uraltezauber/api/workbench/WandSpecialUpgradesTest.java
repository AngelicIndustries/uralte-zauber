package org.fentanylsolutions.uraltezauber.api.workbench;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.wand.BuiltInWandUpgrades;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeData;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class WandSpecialUpgradesTest {

    private static final ResourceLocation FIFTH_SPELL = new ResourceLocation("addon", "fifth");

    @Test
    public void storageUpgradeRaisesCapacityWithoutGrantingManaOrMutatingOriginal() {
        ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
        WandItem wandItem = (WandItem) wand.getItem();
        WandData.setMana(wand, wandItem.getManaCapacity(wand), wandItem.getSpellSlotCount(wand), 321);
        ItemStack upgrade = new ItemStack(ModItems.STORAGE_UPGRADE);

        WandSpecialUpgradeResult result = WandSpecialUpgrades.apply(null, wand, upgrade);

        assertTrue(result.isSuccess());
        assertSame(
            ModItems.NOVICE_WAND,
            result.getUpgradedWand()
                .getItem());
        assertEquals(1, WandUpgradeData.getLevel(result.getUpgradedWand(), BuiltInWandUpgrades.STORAGE));
        assertEquals(805, wandItem.getManaCapacity(result.getUpgradedWand()));
        assertEquals(321, WandData.getMana(result.getUpgradedWand(), 805));
        assertEquals(700, wandItem.getManaCapacity(wand));
        assertEquals(321, WandData.getMana(wand, 700));
        assertEquals(0, upgrade.stackSize);
    }

    @Test
    public void attunementAddsAnEmptySlotWithoutLosingBindingsSelectionOrCooldowns() {
        ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
        WandItem wandItem = (WandItem) wand.getItem();
        int capacity = wandItem.getManaCapacity(wand);
        int oldSlots = wandItem.getSpellSlotCount(wand);
        WandData.setSpell(wand, capacity, oldSlots, 4, FIFTH_SPELL);
        WandData.selectSpell(wand, capacity, oldSlots, 4);
        WandData.setCooldown(wand, capacity, oldSlots, 4, 27);

        WandSpecialUpgradeResult result = WandSpecialUpgrades
            .apply(null, wand, new ItemStack(ModItems.ATTUNEMENT_UPGRADE));

        assertTrue(result.isSuccess());
        ItemStack upgraded = result.getUpgradedWand();
        assertEquals(6, wandItem.getSpellSlotCount(upgraded));
        List<ResourceLocation> spells = WandData.getSpells(upgraded, 6);
        assertEquals(FIFTH_SPELL, spells.get(4));
        assertEquals(WandData.EMPTY_SPELL, spells.get(5));
        assertEquals(4, WandData.getSelectedSlot(upgraded, 6));
        assertEquals(27, WandData.getCooldown(upgraded, 6, 4));
        assertEquals(0, WandData.getCooldown(upgraded, 6, 5));
    }

    @Test
    public void typeAndTotalLimitsFailWithoutConsumingInputs() {
        int oldNoviceLimit = GameplayConfig.noviceWandUpgradeLimit;
        int oldNeutralBonus = GameplayConfig.nonElementalWandUpgradeBonus;
        int oldTypeLimit = GameplayConfig.maximumWandUpgradeLevel;
        try {
            GameplayConfig.noviceWandUpgradeLimit = 1;
            GameplayConfig.nonElementalWandUpgradeBonus = 0;
            GameplayConfig.maximumWandUpgradeLevel = 1;
            ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);

            WandSpecialUpgradeResult first = WandSpecialUpgrades
                .apply(null, wand, new ItemStack(ModItems.STORAGE_UPGRADE));
            assertTrue(first.isSuccess());

            ItemStack secondUpgrade = new ItemStack(ModItems.RANGE_UPGRADE);
            WandSpecialUpgradeResult totalFailure = WandSpecialUpgrades
                .apply(null, first.getUpgradedWand(), secondUpgrade);
            assertEquals(WandSpecialUpgradeResult.Status.TOTAL_LIMIT_REACHED, totalFailure.getStatus());
            assertEquals(1, secondUpgrade.stackSize);

            GameplayConfig.noviceWandUpgradeLimit = 3;
            ItemStack duplicate = new ItemStack(ModItems.STORAGE_UPGRADE);
            WandSpecialUpgradeResult typeFailure = WandSpecialUpgrades.apply(null, first.getUpgradedWand(), duplicate);
            assertEquals(WandSpecialUpgradeResult.Status.TYPE_LIMIT_REACHED, typeFailure.getStatus());
            assertEquals(1, duplicate.stackSize);
        } finally {
            GameplayConfig.noviceWandUpgradeLimit = oldNoviceLimit;
            GameplayConfig.nonElementalWandUpgradeBonus = oldNeutralBonus;
            GameplayConfig.maximumWandUpgradeLevel = oldTypeLimit;
        }
    }

    @Test
    public void castingUpgradeLevelsProduceOfficialModifiers() {
        ItemStack wand = new ItemStack(ModItems.MASTER_WAND);
        WandItem wandItem = (WandItem) wand.getItem();
        WandUpgradeData.setLevel(wand, BuiltInWandUpgrades.RANGE, 2);
        WandUpgradeData.setLevel(wand, BuiltInWandUpgrades.DURATION, 1);
        WandUpgradeData.setLevel(wand, BuiltInWandUpgrades.COOLDOWN, 3);
        WandUpgradeData.setLevel(wand, BuiltInWandUpgrades.BLAST, 2);

        assertEquals(
            1.5,
            wandItem.getSpellModifiers(wand)
                .get(BuiltInSpellModifiers.RANGE),
            0.00001);
        assertEquals(
            1.25,
            wandItem.getSpellModifiers(wand)
                .get(BuiltInSpellModifiers.DURATION),
            0.00001);
        assertEquals(
            1.25,
            wandItem.getSpellModifiers(wand)
                .get(BuiltInSpellModifiers.MINION_LIFETIME),
            0.00001);
        assertEquals(
            0.55,
            wandItem.getSpellModifiers(wand)
                .get(BuiltInSpellModifiers.COOLDOWN),
            0.00001);
        assertEquals(
            1.5,
            wandItem.getSpellModifiers(wand)
                .get(BuiltInSpellModifiers.BLAST_RADIUS),
            0.00001);
    }

    @Test
    public void onlyNeutralWandsReceiveTheNonElementalUpgradeBonus() {
        int oldNoviceLimit = GameplayConfig.noviceWandUpgradeLimit;
        int oldNeutralBonus = GameplayConfig.nonElementalWandUpgradeBonus;
        try {
            GameplayConfig.noviceWandUpgradeLimit = 3;
            GameplayConfig.nonElementalWandUpgradeBonus = 3;
            ItemStack neutralStack = new ItemStack(ModItems.NOVICE_WAND);
            WandItem neutralWand = (WandItem) neutralStack.getItem();
            ItemStack fireStack = new ItemStack(
                ModItems.getWand(org.fentanylsolutions.uraltezauber.api.spell.SpellTier.NOVICE, SpellElement.FIRE));
            WandItem fireWand = (WandItem) fireStack.getItem();

            assertEquals(6, WandSpecialUpgrades.totalLimit(neutralStack, neutralWand));
            assertEquals(3, WandSpecialUpgrades.totalLimit(fireStack, fireWand));
        } finally {
            GameplayConfig.noviceWandUpgradeLimit = oldNoviceLimit;
            GameplayConfig.nonElementalWandUpgradeBonus = oldNeutralBonus;
        }
    }
}
