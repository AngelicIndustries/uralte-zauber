package org.fentanylsolutions.uraltezauber.common.wand;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class WandProgressionTest {

    private static final int CAPACITY = 700;
    private static final int SLOTS = 5;

    @Test
    public void officialProgressionMultipliersComposeInOrder() {
        assertEquals(1, WandProgression.progressionMultiplier(0, false, false, false), 0);
        assertEquals(0.25, WandProgression.progressionMultiplier(5, false, false, false), 0);
        assertEquals(0.7, WandProgression.progressionMultiplier(2, false, false, false), 0.000_001);
        assertEquals(2.25, WandProgression.progressionMultiplier(5, true, true, true), 0.000_001);
        assertThrows(
            IllegalArgumentException.class,
            () -> WandProgression.progressionMultiplier(6, false, false, false));
    }

    @Test
    public void thresholdsDriveReadinessAndClampTheWorkbenchFraction() {
        int oldRequirement = GameplayConfig.apprenticeWandProgressionRequirement;
        boolean oldLegacy = GameplayConfig.legacyWandLevelling;
        try {
            GameplayConfig.apprenticeWandProgressionRequirement = 100;
            GameplayConfig.legacyWandLevelling = false;
            ItemStack stack = new ItemStack(Items.stick);
            WandItem wand = noviceWand();

            assertFalse(WandProgression.isReadyToUpgrade(stack, wand));
            assertEquals(0, WandProgression.progressFraction(stack, wand), 0);

            WandData.setProgression(stack, CAPACITY, SLOTS, 50);
            assertEquals(0.5, WandProgression.progressFraction(stack, wand), 0);
            assertFalse(WandProgression.isReadyToUpgrade(stack, wand));

            WandData.setProgression(stack, CAPACITY, SLOTS, 150);
            assertEquals(1, WandProgression.progressFraction(stack, wand), 0);
            assertTrue(WandProgression.isReadyToUpgrade(stack, wand));

            GameplayConfig.legacyWandLevelling = true;
            assertFalse(WandProgression.isReadyToUpgrade(stack, wand));
        } finally {
            GameplayConfig.apprenticeWandProgressionRequirement = oldRequirement;
            GameplayConfig.legacyWandLevelling = oldLegacy;
        }
    }

    @Test
    public void tierNavigationStopsAtMaster() {
        assertEquals(SpellTier.APPRENTICE, WandProgression.nextTier(SpellTier.NOVICE));
        assertEquals(SpellTier.MASTER, WandProgression.nextTier(SpellTier.ADVANCED));
        assertEquals(null, WandProgression.nextTier(SpellTier.MASTER));
    }

    @Test
    public void elementalPotencyScalesByTierOnlyForMatchingSpells() {
        double oldIncrease = GameplayConfig.elementalWandPotencyIncreasePerTier;
        GameplayConfig.elementalWandPotencyIncreasePerTier = 0.15;
        try {
            assertEquals(1.15, WandProgression.elementalPotencyMultiplier(SpellTier.NOVICE, true), 0.000_001);
            assertEquals(1.30, WandProgression.elementalPotencyMultiplier(SpellTier.APPRENTICE, true), 0.000_001);
            assertEquals(1.45, WandProgression.elementalPotencyMultiplier(SpellTier.ADVANCED, true), 0.000_001);
            assertEquals(1.60, WandProgression.elementalPotencyMultiplier(SpellTier.MASTER, true), 0.000_001);
            assertEquals(1, WandProgression.elementalPotencyMultiplier(SpellTier.MASTER, false), 0);
        } finally {
            GameplayConfig.elementalWandPotencyIncreasePerTier = oldIncrease;
        }
    }

    private static WandItem noviceWand() {
        return new WandItem() {

            @Override
            public int getManaCapacity(ItemStack stack) {
                return CAPACITY;
            }

            @Override
            public int getSpellSlotCount(ItemStack stack) {
                return SLOTS;
            }

            @Override
            public SpellTier getTier(ItemStack stack) {
                return SpellTier.NOVICE;
            }
        };
    }
}
