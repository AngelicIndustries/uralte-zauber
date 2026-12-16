package industries.angelic.uraltezauber.common.block;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.item.ItemMagicCrystal;

public final class BlockCrystal extends BlockCrystalSource {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    BlockCrystal() {
        super(Material.iron, 9);
        setBlockName("uraltezauber.crystal_block");
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(5.0F);
        setResistance(10.0F);
        setHarvestLevel("pickaxe", 2);
    }

    @Override
    protected Item intactDrop() {
        return Item.getItemFromBlock(this);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return world.getBlockMetadata(x, y, z) & 7;
    }

    @Override
    public int damageDropped(int metadata) {
        return normalizeMetadata(metadata);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return icons[normalizeMetadata(metadata & 7)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[SpellElement.values().length];
        for (SpellElement element : SpellElement.values()) {
            String name = "crystal_block_" + element.getSerializedName();
            icons[ItemMagicCrystal.metadataFor(element)] = register.registerIcon("uraltezauber:" + name);
        }
        blockIcon = icons[0];
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List variants) {
        for (SpellElement element : SpellElement.values()) {
            variants.add(new ItemStack(item, 1, ItemMagicCrystal.metadataFor(element)));
        }
    }

    static int normalizeMetadata(int metadata) {
        return ItemMagicCrystal.metadataFor(ItemMagicCrystal.elementFor(metadata));
    }
}
