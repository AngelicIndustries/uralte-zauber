package org.fentanylsolutions.uraltezauber.common.block;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.item.ItemMagicCrystal;

public final class ItemBlockCrystal extends ItemBlock {

    public ItemBlockCrystal(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int metadata) {
        return BlockCrystal.normalizeMetadata(metadata);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        SpellElement element = ItemMagicCrystal.elementFor(stack == null ? 0 : stack.getItemDamage());
        return element == SpellElement.MAGIC ? "tile.uraltezauber.crystal_block"
            : "tile.uraltezauber.crystal_block_" + element.getSerializedName();
    }
}
