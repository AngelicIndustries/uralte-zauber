package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.junit.Test;

public class ItemSpectralPickaxeTest {

    private static final Block PICKAXE_BLOCK = new TestBlock(Material.rock, true);
    private static final Block INEFFECTIVE_BLOCK = new TestBlock(Material.ground, false);

    @Test
    public void scalesMiningSpeedAndHarvestLevelWithOfficialPotencyFormula() {
        ItemSpectralPickaxe pickaxe = new ItemSpectralPickaxe();
        ItemStack stack = new ItemStack(pickaxe);
        ConjuredItemData.initialize(stack, 100, 2400, 1.5);

        assertEquals(2400, pickaxe.getMaxDamage(stack));
        assertEquals(9, pickaxe.func_150893_a(stack, PICKAXE_BLOCK), 0);
        assertEquals(1, pickaxe.func_150893_a(stack, INEFFECTIVE_BLOCK), 0);
        assertEquals(3, pickaxe.getHarvestLevel(stack, "pickaxe"));

        ConjuredItemData.initialize(stack, 100, 2400, 1.81);
        assertEquals(4, pickaxe.getHarvestLevel(stack, "pickaxe"));
    }

    @Test
    public void cannotBeRepairedBookEnchantedOrDropped() {
        ItemSpectralPickaxe pickaxe = new ItemSpectralPickaxe();
        ItemStack stack = new ItemStack(pickaxe);

        assertEquals(0, pickaxe.getItemEnchantability());
        assertFalse(pickaxe.getIsRepairable(stack, new ItemStack(new Item())));
        assertFalse(pickaxe.isBookEnchantable(stack, new ItemStack(new Item())));
        assertFalse(pickaxe.onDroppedByPlayer(stack, null));
    }

    private static final class TestBlock extends Block {

        private TestBlock(Material material, boolean pickaxeEffective) {
            super(material);
            if (pickaxeEffective) {
                setHarvestLevel("pickaxe", 0);
            }
        }
    }
}
