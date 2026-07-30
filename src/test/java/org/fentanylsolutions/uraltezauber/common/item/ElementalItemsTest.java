package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.api.mana.ManaSourceItem;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class ElementalItemsTest {

    @Test
    public void allTwentyEightElementalWandsHaveStableTierAndElementIdentity() {
        Set<Item> elementalWands = new HashSet<>();
        for (SpellTier tier : SpellTier.values()) {
            assertSame(ModItems.getWand(tier), ModItems.getWand(tier, null));
            assertSame(ModItems.getWand(tier), ModItems.getWand(tier, SpellElement.MAGIC));
            for (SpellElement element : SpellElement.values()) {
                if (element == SpellElement.MAGIC) {
                    continue;
                }
                Item item = ModItems.getWand(tier, element);
                assertNotNull(item);
                assertNotSame(ModItems.getWand(tier), item);
                assertSame(item, UralteZauberAPI.getBuiltInWand(tier, element));
                WandItem wand = (WandItem) item;
                ItemStack stack = new ItemStack(item);
                assertEquals(tier, wand.getTier(stack));
                assertEquals(element, wand.getElement(stack));
                assertEquals(
                    "item.uraltezauber." + tier.getSerializedName() + "_" + element.getSerializedName() + "_wand",
                    item.getUnlocalizedName());
                elementalWands.add(item);
            }
        }
        assertEquals(28, elementalWands.size());
    }

    @Test
    public void crystalMetadataIsExplicitStableAndAllVariantsHaveEqualMana() {
        int oldMana = GameplayConfig.manaPerMagicCrystal;
        GameplayConfig.manaPerMagicCrystal = 137;
        try {
            List<ItemStack> variants = new ArrayList<>();
            ModItems.MAGIC_CRYSTAL
                .getSubItems(ModItems.MAGIC_CRYSTAL, ModItems.MAGIC_CRYSTAL.getCreativeTab(), variants);

            assertEquals(8, variants.size());
            for (SpellElement element : SpellElement.values()) {
                int metadata = ItemMagicCrystal.metadataFor(element);
                ItemStack stack = ModItems.MAGIC_CRYSTAL.createStack(element);
                ItemStack apiStack = UralteZauberAPI.createBuiltInMagicCrystal(element);
                assertEquals(metadata, stack.getItemDamage());
                assertEquals(metadata, apiStack.getItemDamage());
                assertEquals(element, ModItems.MAGIC_CRYSTAL.getElement(stack));
                assertEquals(element, ItemMagicCrystal.elementFor(metadata));
                assertEquals(137, ((ManaSourceItem) stack.getItem()).getManaValue(stack));
            }
            assertEquals(SpellElement.MAGIC, ItemMagicCrystal.elementFor(-1));
            assertEquals(SpellElement.MAGIC, ItemMagicCrystal.elementFor(8));
        } finally {
            GameplayConfig.manaPerMagicCrystal = oldMana;
        }
    }
}
