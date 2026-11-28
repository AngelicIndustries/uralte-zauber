package industries.angelic.uraltezauber.common.block;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.item.ItemMagicCrystal;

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
