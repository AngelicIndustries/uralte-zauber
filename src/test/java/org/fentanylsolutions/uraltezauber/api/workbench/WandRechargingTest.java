package org.fentanylsolutions.uraltezauber.api.workbench;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.mana.ManaSourceItem;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.workbench.WandRechargeResult.Status;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class WandRechargingTest {

    private static final int CAPACITY = 700;
    private static final int SLOT_COUNT = 5;
    private static final TestWandItem WAND = new TestWandItem();

    @Test
    public void consumesOnlyEnoughSourcesAndCanonicalizesAFullWand() {
        ItemStack wand = wandAt(650);
        ItemStack crystals = new ItemStack(new TestManaSourceItem(100), 3);

        WandRechargeResult result = WandRecharging.recharge(wand, crystals);

        assertTrue(result.isSuccess());
        assertEquals(Status.SUCCESS, result.getStatus());
        assertEquals(50, result.getManaRestored());
        assertEquals(1, result.getItemsConsumed());
        assertEquals(2, crystals.stackSize);
        assertEquals(CAPACITY, WandData.getMana(wand, CAPACITY));
        assertNull(wand.getTagCompound());
    }

    @Test
    public void consumesAllAvailableSourcesWhenTheyCannotFillTheWand() {
        ItemStack wand = wandAt(350);
        ItemStack crystals = new ItemStack(new TestManaSourceItem(100), 2);

        WandRechargeResult result = WandRecharging.recharge(wand, crystals);

        assertEquals(Status.SUCCESS, result.getStatus());
        assertEquals(200, result.getManaRestored());
        assertEquals(2, result.getItemsConsumed());
        assertEquals(0, crystals.stackSize);
        assertEquals(550, WandData.getMana(wand, CAPACITY));
    }

    @Test
    public void fullAndInvalidInputsNeverMutateEitherStack() {
        ItemStack fullWand = new ItemStack(WAND);
        ItemStack crystals = new ItemStack(new TestManaSourceItem(100), 2);
        assertEquals(
            Status.ALREADY_FULL,
            WandRecharging.recharge(fullWand, crystals)
                .getStatus());
        assertEquals(2, crystals.stackSize);
        assertNull(fullWand.getTagCompound());

        ItemStack emptyWand = wandAt(0);
        assertEquals(
            Status.INVALID_SOURCE,
            WandRecharging.recharge(emptyWand, new ItemStack(new TestManaSourceItem(0)))
                .getStatus());
        assertEquals(0, WandData.getMana(emptyWand, CAPACITY));
        assertEquals(
            Status.INVALID_WAND,
            WandRecharging.recharge(new ItemStack(new Item()), crystals)
                .getStatus());
        assertEquals(2, crystals.stackSize);
    }

    @Test
    public void largeAddonManaValuesCannotOverflowTheTransaction() {
        ItemStack wand = wandAt(1);
        ItemStack source = new ItemStack(new TestManaSourceItem(Integer.MAX_VALUE), 1);

        WandRechargeResult result = WandRecharging.recharge(wand, source);

        assertEquals(Status.SUCCESS, result.getStatus());
        assertEquals(CAPACITY - 1, result.getManaRestored());
        assertEquals(1, result.getItemsConsumed());
        assertEquals(CAPACITY, WandData.getMana(wand, CAPACITY));
    }

    @Test
    public void builtInCrystalFamilyUsesConfiguredValuesAndExactFinalRecharge() {
        int previousShardValue = GameplayConfig.manaPerCrystalShard;
        int previousCrystalValue = GameplayConfig.manaPerMagicCrystal;
        int previousGrandValue = GameplayConfig.manaPerGrandCrystal;
        GameplayConfig.manaPerCrystalShard = 10;
        GameplayConfig.manaPerMagicCrystal = 100;
        GameplayConfig.manaPerGrandCrystal = 400;
        try {
            assertEquals(10, manaValue(ModItems.CRYSTAL_SHARD));
            assertEquals(100, manaValue(ModItems.MAGIC_CRYSTAL));
            assertEquals(400, manaValue(ModItems.GRAND_CRYSTAL));

            ItemStack wand = wandAt(350);
            ItemStack grandCrystal = new ItemStack(ModItems.GRAND_CRYSTAL);
            WandRechargeResult result = WandRecharging.recharge(wand, grandCrystal);

            assertEquals(Status.SUCCESS, result.getStatus());
            assertEquals(350, result.getManaRestored());
            assertEquals(1, result.getItemsConsumed());
            assertEquals(0, grandCrystal.stackSize);
            assertEquals(CAPACITY, WandData.getMana(wand, CAPACITY));
        } finally {
            GameplayConfig.manaPerCrystalShard = previousShardValue;
            GameplayConfig.manaPerMagicCrystal = previousCrystalValue;
            GameplayConfig.manaPerGrandCrystal = previousGrandValue;
        }
    }

    private static int manaValue(Item item) {
        return ((ManaSourceItem) item).getManaValue(new ItemStack(item));
    }

    private static ItemStack wandAt(int mana) {
        ItemStack wand = new ItemStack(WAND);
        WandData.setMana(wand, CAPACITY, SLOT_COUNT, mana);
        return wand;
    }

    private static final class TestWandItem extends Item implements WandItem {

        @Override
        public int getManaCapacity(ItemStack stack) {
            return CAPACITY;
        }

        @Override
        public int getSpellSlotCount(ItemStack stack) {
            return SLOT_COUNT;
        }

        @Override
        public SpellTier getTier(ItemStack stack) {
            return SpellTier.NOVICE;
        }
    }

    private static final class TestManaSourceItem extends Item implements ManaSourceItem {

        private final int manaValue;

        private TestManaSourceItem(int manaValue) {
            this.manaValue = manaValue;
        }

        @Override
        public int getManaValue(ItemStack stack) {
            return manaValue;
        }
    }
}
