package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Seven elemental dusts; metadata uses the same stable mapping as crystals. */
public final class ItemSpectralDust extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    ItemSpectralDust() {
        setUnlocalizedName("uraltezauber.spectral_dust");
        setCreativeTab(CreativeTabs.tabMaterials);
        setHasSubtypes(true);
        setMaxStackSize(16);
    }

    public ItemStack createStack(SpellElement element) {
        if (element == null || element == SpellElement.MAGIC)
            throw new IllegalArgumentException("Dust requires an element");
        return new ItemStack(this, 1, ItemMagicCrystal.metadataFor(element));
    }

    public static SpellElement elementOf(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof ItemSpectralDust)) return null;
        SpellElement element = ItemMagicCrystal.elementFor(stack.getItemDamage());
        return element == SpellElement.MAGIC ? null : element;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        SpellElement element = elementOf(stack);
        return "item.uraltezauber.spectral_dust" + (element == null ? "" : "_" + element.getSerializedName());
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        SpellElement element = elementOf(stack);
        return (element == null ? "" : SpellTranslations.elementFormatting(element))
            + super.getItemStackDisplayName(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        icons = new IIcon[8];
        icons[0] = register.registerIcon("uraltezauber:spectral_dust");
        for (SpellElement element : SpellElement.values()) if (element != SpellElement.MAGIC) {
            icons[ItemMagicCrystal.metadataFor(element)] = register
                .registerIcon("uraltezauber:spectral_dust_" + element.getSerializedName());
        }
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int metadata) {
        return icons[Math.max(0, Math.min(7, metadata))];
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (SpellElement element : SpellElement.values())
            if (element != SpellElement.MAGIC) list.add(createStack(element));
    }
}
