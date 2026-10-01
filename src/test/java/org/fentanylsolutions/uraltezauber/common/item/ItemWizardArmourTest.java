package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.ISpecialArmor;

import org.fentanylsolutions.uraltezauber.api.mana.ManaRecharging;
import org.fentanylsolutions.uraltezauber.api.mana.ManaSourceItem;
import org.fentanylsolutions.uraltezauber.api.workbench.WandRechargeResult;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class ItemWizardArmourTest {

    @Test
    public void fullSetHasSilkProtectionAndDepletedPiecesRemainIntactButStopProtecting() {
        int[] protection = { 2, 5, 4, 2 };
        int[] capacity = { 165, 240, 225, 195 };
        EntityZombie wearer = new EntityZombie(new SpellTestWorld());
        ItemStack[] equipment = new ItemStack[4];
        for (int slot = 0; slot < 4; slot++) {
            ItemWizardArmour armour = new ItemWizardArmour(slot, "test_" + slot);
            ItemStack stack = equipment[slot] = new ItemStack(armour);
            assertEquals(capacity[slot], armour.getMana(stack));
            assertEquals(protection[slot], armour.getArmorDisplay(null, stack, slot));
            assertFalse(armour.isRepairable());
            assertEquals(0, armour.getProperties(wearer, stack, DamageSource.fall, 10, slot).AbsorbRatio, 0);
        }
        assertEquals(
            4.8F,
            ISpecialArmor.ArmorProperties.ApplyArmor(wearer, equipment, DamageSource.causeMobDamage(wearer), 10),
            .0001F);
        for (int slot = 0; slot < 4; slot++) {
            ItemStack stack = equipment[slot];
            ItemWizardArmour armour = (ItemWizardArmour) stack.getItem();
            assertTrue(armour.getMana(stack) < capacity[slot]);
            stack.damageItem(1000, wearer);
            assertEquals(1, stack.stackSize);
            assertEquals(0, armour.getMana(stack));
            assertEquals(0, armour.protection(stack));
            stack.setItemDamage(0); // Ordinary repair helpers cannot refill mana.
            assertEquals(0, armour.getMana(stack));
        }
        assertEquals(
            10,
            ISpecialArmor.ArmorProperties.ApplyArmor(wearer, equipment, DamageSource.causeMobDamage(wearer), 10),
            0);
    }

    @Test
    public void rechargeUsesEachSourcesValueClampsToCapacityAndPreservesOtherNbt() {
        ItemWizardArmour armour = new ItemWizardArmour(1, "test_robe");
        ItemStack stack = new ItemStack(armour);
        stack.setStackDisplayName("My robe");
        armour.setMana(stack, 0);
        ItemStack smallCrystals = new ItemStack(new TestSource(10), 3);
        assertEquals(
            30,
            ManaRecharging.recharge(stack, smallCrystals)
                .getManaRestored());
        assertEquals(0, smallCrystals.stackSize);
        assertEquals(30, armour.getMana(stack));
        ItemStack crystals = new ItemStack(new TestSource(100), 3);
        WandRechargeResult result = ManaRecharging.recharge(stack, crystals);
        assertEquals(210, result.getManaRestored());
        assertEquals(3, result.getItemsConsumed());
        assertEquals(240, armour.getMana(stack));
        assertEquals("My robe", stack.getDisplayName());
        ItemStack extra = new ItemStack(new TestSource(100), 2);
        assertEquals(
            WandRechargeResult.Status.ALREADY_FULL,
            ManaRecharging.recharge(stack, extra)
                .getStatus());
        assertEquals(2, extra.stackSize);
        armour.setMana(stack, -100);
        assertEquals(0, armour.getMana(stack));
        armour.setMana(stack, Integer.MAX_VALUE);
        assertEquals(240, armour.getMana(stack));
        assertEquals(240, armour.getMana(stack.copy()));
    }

    @Test
    public void workbenchAcceptsArmourWithoutBookSocketsAndRefusesUnauthorisedRecharge() {
        TileEntityArcaneWorkbench table = new TileEntityArcaneWorkbench();
        ItemWizardArmour armour = new ItemWizardArmour(0, "test_hat");
        ItemStack hat = new ItemStack(armour);
        armour.setMana(hat, 0);
        assertTrue(table.isItemValidForSlot(TileEntityArcaneWorkbench.CENTER_SLOT, hat));
        table.setInventorySlotContents(TileEntityArcaneWorkbench.CENTER_SLOT, hat);
        table.setInventorySlotContents(TileEntityArcaneWorkbench.CRYSTAL_SLOT, new ItemStack(new TestSource(100), 4));
        assertEquals(0, armour.getWorkbenchSpellSlotCount(hat));
        assertFalse(table.isItemValidForSlot(0, new ItemStack(ModItems.SPELL_BOOK)));
        table.applyWorkbenchItem(null);
        assertEquals(0, armour.getMana(hat));
        assertEquals(4, table.getStackInSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT).stackSize);
        assertEquals(
            WandRechargeResult.Status.WRONG_SIDE,
            table.rechargeItem(null)
                .getStatus());
    }

    private static final class TestSource extends Item implements ManaSourceItem {

        private final int value;

        TestSource(int value) {
            this.value = value;
        }

        @Override
        public int getManaValue(ItemStack stack) {
            return value;
        }
    }
}
