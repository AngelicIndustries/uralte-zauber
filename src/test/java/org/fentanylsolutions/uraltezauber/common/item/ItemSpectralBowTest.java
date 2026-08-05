package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.junit.Test;

public class ItemSpectralBowTest {

    @Test
    public void usesResolvedLifetimeAndOfficialDrawCurve() {
        ItemSpectralBow bow = new ItemSpectralBow();
        ItemStack stack = new ItemStack(bow);
        ConjuredItemData.initialize(stack, 100, 2400, 1.5);

        assertEquals(2400, bow.getMaxDamage(stack));
        assertEquals(0, ItemSpectralBow.getDrawPower(0), 0);
        assertEquals(0.07, ItemSpectralBow.getDrawPower(2), 0.001);
        assertEquals(1, ItemSpectralBow.getDrawPower(20), 0);
        assertEquals(1, ItemSpectralBow.getDrawPower(60), 0);
    }

    @Test
    public void cannotBeRepairedBookEnchantedOrDropped() {
        ItemSpectralBow bow = new ItemSpectralBow();
        ItemStack stack = new ItemStack(bow);

        assertEquals(0, bow.getItemEnchantability());
        assertFalse(bow.getIsRepairable(stack, new ItemStack(new Item())));
        assertFalse(bow.isBookEnchantable(stack, new ItemStack(new Item())));
        assertFalse(bow.onDroppedByPlayer(stack, null));
    }

    @Test
    public void usesVanillaPullingFrameThresholds() {
        assertEquals(-1, ItemSpectralBow.getPullIconStage(0));
        assertEquals(0, ItemSpectralBow.getPullIconStage(1));
        assertEquals(0, ItemSpectralBow.getPullIconStage(13));
        assertEquals(1, ItemSpectralBow.getPullIconStage(14));
        assertEquals(1, ItemSpectralBow.getPullIconStage(17));
        assertEquals(2, ItemSpectralBow.getPullIconStage(18));
        assertEquals(2, ItemSpectralBow.getPullIconStage(40));
    }
}
