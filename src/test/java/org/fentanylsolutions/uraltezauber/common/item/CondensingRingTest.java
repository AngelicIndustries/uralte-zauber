package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactType;
import org.fentanylsolutions.uraltezauber.api.wand.BuiltInWandUpgrades;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeData;
import org.fentanylsolutions.uraltezauber.common.wand.WandUpgradeEffects;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class CondensingRingTest {

    @Test
    public void rechargesOnlyHotbarWandsAndClampsWithoutChangingOtherData() {
        ItemStack[] inventory = new ItemStack[36];
        inventory[0] = new ItemStack(ModItems.NOVICE_WAND);
        inventory[4] = new ItemStack(ModItems.WIZARD_HAT);
        inventory[8] = new ItemStack(ModItems.MASTER_WAND);
        inventory[9] = new ItemStack(ModItems.NOVICE_WAND);
        WandItem novice = (WandItem) inventory[0].getItem();
        WandItem master = (WandItem) inventory[8].getItem();
        novice.setMana(inventory[0], 20);
        novice.setMana(inventory[9], 0);
        ModItems.WIZARD_HAT.setMana(inventory[4], 0);
        master.setMana(inventory[8], master.getManaCapacity(inventory[8]) - 1);
        inventory[0].setStackDisplayName("My wand");
        WandUpgradeData.setLevel(inventory[0], BuiltInWandUpgrades.STORAGE, 1);
        WandUpgradeData.setLevel(inventory[0], BuiltInWandUpgrades.CONDENSER, 1);
        WandData.setProgression(
            inventory[0],
            novice.getManaCapacity(inventory[0]),
            novice.getSpellSlotCount(inventory[0]),
            42);

        assertFalse(ArtefactEventHandler.rechargeHotbar(inventory, 0));
        assertEquals(20, novice.getMana(inventory[0]));
        assertTrue(ArtefactEventHandler.rechargeHotbar(inventory, 1));
        assertTrue(ArtefactEventHandler.rechargeHotbar(inventory, 2));
        assertEquals(23, novice.getMana(inventory[0]));
        assertEquals(master.getManaCapacity(inventory[8]), master.getMana(inventory[8]));
        assertEquals(0, novice.getMana(inventory[9]));
        assertEquals(0, ModItems.WIZARD_HAT.getMana(inventory[4]));
        assertEquals("My wand", inventory[0].getDisplayName());
        assertEquals(42, WandData.getProgression(inventory[0]));
        assertEquals(1, WandUpgradeData.getLevel(inventory[0], BuiltInWandUpgrades.STORAGE));

        int oldInterval = GameplayConfig.condenserTickInterval;
        double oldAmount = GameplayConfig.condenserAmountMultiplier;
        try {
            GameplayConfig.condenserTickInterval = 50;
            GameplayConfig.condenserAmountMultiplier = 1;
            SpellTestWorld world = new SpellTestWorld();
            world.setTotalWorldTime(150);
            assertTrue(WandUpgradeEffects.tickCondenser(world, inventory[0]));
            assertEquals(24, novice.getMana(inventory[0]));
        } finally {
            GameplayConfig.condenserTickInterval = oldInterval;
            GameplayConfig.condenserAmountMultiplier = oldAmount;
        }
        novice.setMana(inventory[0], novice.getManaCapacity(inventory[0]));
        assertFalse(ArtefactEventHandler.rechargeHotbar(inventory, 2));
    }

    @Test
    public void ringUsesExistingBaublesContractAndLiveEnableSetting() {
        ItemArtefact ring = ModItems.RING_CONDENSING;
        ItemStack stack = new ItemStack(ring);
        assertEquals(ArtefactType.RING, ring.getArtefactType());
        assertEquals(baubles.api.BaubleType.RING, ring.getBaubleType(stack));
        assertEquals(EnumRarity.rare, ring.getRarity(stack));
        assertNotNull(getClass().getResource("/assets/uraltezauber/textures/items/ring_condensing.png"));
        boolean enabled = GameplayConfig.enableRingOfCondensing;
        try {
            GameplayConfig.enableRingOfCondensing = true;
            assertTrue(ring.isArtefactEnabled());
            assertTrue(ring.canEquip(stack, null));
            GameplayConfig.enableRingOfCondensing = false;
            assertFalse(ring.isArtefactEnabled());
            assertFalse(ring.canEquip(stack, null));
            assertTrue(ring.canUnequip(stack, null));
        } finally {
            GameplayConfig.enableRingOfCondensing = enabled;
        }
    }
}
