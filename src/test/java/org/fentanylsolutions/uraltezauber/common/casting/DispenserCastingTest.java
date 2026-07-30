package org.fentanylsolutions.uraltezauber.common.casting;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.scroll.SpellScrollItem;
import org.junit.Test;

public class DispenserCastingTest {

    private static final ResourceLocation FLAME_RAY = new ResourceLocation("uraltezauber", "flame_ray");
    private static final ResourceLocation OTHER = new ResourceLocation("addon", "other");

    @Test
    public void renewalAcceptsOnlyMatchingCoreOrAddonScrolls() {
        TileEntityDispenser dispenser = new TileEntityDispenser();
        TestScroll flameRayScroll = new TestScroll(FLAME_RAY);
        TestScroll otherScroll = new TestScroll(OTHER);
        dispenser.setInventorySlotContents(1, new ItemStack(flameRayScroll, 3));
        dispenser.setInventorySlotContents(3, new ItemStack(otherScroll, 2));
        dispenser.setInventorySlotContents(5, new ItemStack(flameRayScroll, 1));
        dispenser.setInventorySlotContents(7, new ItemStack(new Item(), 64));

        assertEquals(Arrays.asList(1, 5), DispenserCasting.matchingScrollSlots(dispenser, FLAME_RAY));
        assertEquals(Collections.singletonList(3), DispenserCasting.matchingScrollSlots(dispenser, OTHER));
    }

    private static final class TestScroll extends Item implements SpellScrollItem {

        private final ResourceLocation spellId;

        private TestScroll(ResourceLocation spellId) {
            this.spellId = spellId;
        }

        @Override
        public ResourceLocation getSpellId(ItemStack stack) {
            return spellId;
        }
    }
}
