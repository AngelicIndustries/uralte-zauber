package org.fentanylsolutions.uraltezauber.api.wand;

import static org.junit.Assert.assertEquals;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class WandUpgradeDataTest {

    private static final ResourceLocation ABSENT_ADDON_UPGRADE = new ResourceLocation("absent_addon", "upgrade");

    @Test
    public void upgradeStateSurvivesOrdinaryWandCanonicalization() {
        ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
        WandUpgradeData.setLevel(wand, BuiltInWandUpgrades.STORAGE, 2);
        WandUpgradeData.setLevel(wand, ABSENT_ADDON_UPGRADE, 4);

        int capacity = ((WandItem) wand.getItem()).getManaCapacity(wand);
        WandData.setMana(wand, capacity, GameplayConfig.baseWandSpellSlots, 123);
        WandData.setProgression(wand, capacity, GameplayConfig.baseWandSpellSlots, 456);

        assertEquals(2, WandUpgradeData.getLevel(wand, BuiltInWandUpgrades.STORAGE));
        assertEquals(4, WandUpgradeData.getLevel(wand, ABSENT_ADDON_UPGRADE));
        assertEquals(6, WandUpgradeData.getTotalLevel(wand));
        assertEquals(123, WandData.getMana(wand, capacity));
        assertEquals(456, WandData.getProgression(wand));
    }

    @Test
    public void zeroLevelsAreRemovedWithoutTouchingOtherRootData() {
        ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
        WandData.setProgression(wand, GameplayConfig.noviceWandManaCapacity, GameplayConfig.baseWandSpellSlots, 42);
        WandUpgradeData.setLevel(wand, BuiltInWandUpgrades.STORAGE, 1);

        WandUpgradeData.setLevel(wand, BuiltInWandUpgrades.STORAGE, 0);

        assertEquals(0, WandUpgradeData.getTotalLevel(wand));
        assertEquals(42, WandData.getProgression(wand));
    }
}
