package org.fentanylsolutions.uraltezauber.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.item.ItemMagicCrystal;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockCrystal extends Block {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    BlockCrystal() {
        super(Material.iron);
        setBlockName("uraltezauber.crystal_block");
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(5.0F);
        setResistance(10.0F);
        setHarvestLevel("pickaxe", 2);
    }

    @Override
    public int damageDropped(int metadata) {
        return normalizeMetadata(metadata);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return icons[normalizeMetadata(metadata)];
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
