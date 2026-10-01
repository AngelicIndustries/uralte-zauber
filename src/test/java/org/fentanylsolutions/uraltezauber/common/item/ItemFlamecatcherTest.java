package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.junit.Test;

public class ItemFlamecatcherTest {

    @Test
    public void drawsTwiceAsFastWithoutChangingSpectralBow() {
        ItemFlamecatcher flame = new ItemFlamecatcher();
        assertEquals(1, flame.drawPower(10), 0);
        assertEquals(1, flame.drawPower(Integer.MAX_VALUE), 0);
        assertEquals(0, flame.drawPower(-1), 0);
        assertEquals(5F / 12, flame.drawPower(5), 0.0001);
        assertEquals(5F / 12, new ItemSpectralBow().drawPower(10), 0.0001);
        assertEquals(2, flame.pullIconStage(9));
        assertEquals(0, flame.pullIconStage(6));
    }

    @Test
    public void finalShotDismissesAndCannotFireAgain() {
        ItemStack stack = new ItemStack(new ItemFlamecatcher());
        ConjuredItemData.initialize(stack, 100, 900, 2);
        ItemFlamecatcher.initialize(stack, 2, 16, 15, 40);
        assertTrue(ItemFlamecatcher.consumeShot(stack, 150));
        assertFalse(ConjuredItemData.isDismissing(stack));
        assertEquals(1, ItemFlamecatcher.shotsRemaining(stack));
        assertTrue(ItemFlamecatcher.consumeShot(stack, 150));
        assertTrue(ConjuredItemData.isDismissing(stack));
        assertEquals(8, ConjuredItemData.getRemainingLifetime(stack, 150, 900));
        assertFalse(ItemFlamecatcher.consumeShot(stack, 151));
        assertEquals(0, ItemFlamecatcher.shotsRemaining(stack));
    }

    @Test
    public void shotsAndLifetimeSurviveStackCopy() {
        ItemStack stack = new ItemStack(new ItemFlamecatcher());
        ConjuredItemData.initialize(stack, 100, 1800, 2);
        ItemFlamecatcher.initialize(stack, 10, 16, 15, 40);
        ItemFlamecatcher.consumeShot(stack, 101);
        ItemStack loaded = stack.copy();
        assertEquals(9, ItemFlamecatcher.shotsRemaining(loaded));
        assertEquals(1800, loaded.getMaxDamage());
        assertFalse(
            loaded.getItem()
                .onDroppedByPlayer(loaded, null));
    }
}
