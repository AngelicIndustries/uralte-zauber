package org.fentanylsolutions.uraltezauber.common.block;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.item.ItemMagicCrystal;
import org.junit.Test;

public class BlockCrystalTest {

    @Test
    public void metadataIsPreservedForAllEightVariants() {
        BlockCrystal block = new BlockCrystal();
        ItemBlockCrystal item = new ItemBlockCrystal(block);
        List<ItemStack> variants = new ArrayList<>();

        block.getSubBlocks(item, block.getCreativeTabToDisplayOn(), variants);

        assertEquals(8, variants.size());
        for (SpellElement element : SpellElement.values()) {
            int metadata = ItemMagicCrystal.metadataFor(element);
            assertEquals(metadata, block.damageDropped(metadata));
            assertEquals(metadata, item.getMetadata(metadata));
            assertEquals(
                metadata,
                variants.get(metadata)
                    .getItemDamage());
        }
        assertEquals(0, block.damageDropped(-1));
        assertEquals(0, block.damageDropped(8));
        assertEquals(0, item.getMetadata(-1));
        assertEquals(0, item.getMetadata(8));
    }

    @Test
    public void variantsUseOfficialNames() {
        BlockCrystal block = new BlockCrystal();
        ItemBlockCrystal item = new ItemBlockCrystal(block);

        assertEquals("tile.uraltezauber.crystal_block", item.getUnlocalizedName(new ItemStack(item, 1, 0)));
        for (SpellElement element : SpellElement.values()) {
            if (element == SpellElement.MAGIC) {
                continue;
            }
            int metadata = ItemMagicCrystal.metadataFor(element);
            assertEquals(
                "tile.uraltezauber.crystal_block_" + element.getSerializedName(),
                item.getUnlocalizedName(new ItemStack(item, 1, metadata)));
        }
    }
}
