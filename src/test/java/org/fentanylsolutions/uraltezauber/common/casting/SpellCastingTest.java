package org.fentanylsolutions.uraltezauber.common.casting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.InventoryEnderChest;

import org.junit.Test;

public class SpellCastingTest {

    @Test
    public void enderChestInterruptsHeldCastingAndClosingAllowsNextGesture() {
        var inventory = new ContainerChest(new InventoryPlayer(null), new InventoryEnderChest());
        var enderChest = new ContainerChest(new InventoryPlayer(null), new InventoryEnderChest());
        assertFalse(SpellCasting.hasOpenCastingContainer(inventory, inventory));
        assertTrue(SpellCasting.hasOpenCastingContainer(enderChest, inventory));
        assertFalse(SpellCasting.hasOpenCastingContainer(inventory, inventory));
    }

    @Test
    public void distributesOfficialContinuousCostAcrossHalfSeconds() {
        assertEquals(3, SpellCasting.distributedManaCost(5, 0));
        assertEquals(0, SpellCasting.distributedManaCost(5, 1));
        assertEquals(2, SpellCasting.distributedManaCost(5, 10));
        assertEquals(3, SpellCasting.distributedManaCost(5, 20));
        assertEquals(2, SpellCasting.distributedManaCost(5, 30));
    }

    @Test
    public void evenContinuousCostSplitsWithoutRemainder() {
        assertEquals(2, SpellCasting.distributedManaCost(4, 0));
        assertEquals(2, SpellCasting.distributedManaCost(4, 10));
    }

    @Test
    public void rejectsInvalidContinuousCostInputs() {
        assertThrows(IllegalArgumentException.class, () -> SpellCasting.distributedManaCost(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> SpellCasting.distributedManaCost(1, -1));
    }

    @Test
    public void chargeProgressClampsToTheAuthoritativeDuration() {
        assertEquals(0, SpellCasting.chargeProgress(0, 10, 0), 0);
        assertEquals(0.55F, SpellCasting.chargeProgress(5, 10, 0.5F), 0.0001F);
        assertEquals(1, SpellCasting.chargeProgress(10, 10, 0.5F), 0);
        assertEquals(0, SpellCasting.chargeProgress(-1, 10, 0), 0);
        assertEquals(0, SpellCasting.chargeProgress(5, 0, 0), 0);
    }
}
