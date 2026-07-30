package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import org.fentanylsolutions.uraltezauber.api.mana.ManaSourceItem;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemMagicCrystal extends Item implements ManaSourceItem {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    ItemMagicCrystal() {
        setCreativeTab(CreativeTabs.tabMaterials);
        setHasSubtypes(true);
        setMaxDamage(0);
        setUnlocalizedName("uraltezauber.magic_crystal");
    }

    @Override
    public int getManaValue(ItemStack stack) {
        return GameplayConfig.manaPerMagicCrystal;
    }

    public ItemStack createStack(SpellElement element) {
        return new ItemStack(this, 1, metadataFor(element));
    }

    public SpellElement getElement(ItemStack stack) {
        return elementFor(stack == null ? 0 : stack.getItemDamage());
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        SpellElement element = getElement(stack);
        return element == SpellElement.MAGIC ? "item.uraltezauber.magic_crystal"
            : "item.uraltezauber.crystal_" + element.getSerializedName();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        icons = new IIcon[SpellElement.values().length];
        for (SpellElement element : SpellElement.values()) {
            String suffix = element == SpellElement.MAGIC ? "" : "_" + element.getSerializedName();
            icons[metadataFor(element)] = register.registerIcon("uraltezauber:magic_crystal" + suffix);
        }
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int metadata) {
        return icons[metadataFor(elementFor(metadata))];
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (SpellElement element : SpellElement.values()) {
            list.add(createStack(element));
        }
    }

    public static int metadataFor(SpellElement element) {
        return switch (element) {
            case MAGIC -> 0;
            case FIRE -> 1;
            case ICE -> 2;
            case LIGHTNING -> 3;
            case NECROMANCY -> 4;
            case EARTH -> 5;
            case SORCERY -> 6;
            case HEALING -> 7;
        };
    }

    public static SpellElement elementFor(int metadata) {
        return switch (metadata) {
            case 1 -> SpellElement.FIRE;
            case 2 -> SpellElement.ICE;
            case 3 -> SpellElement.LIGHTNING;
            case 4 -> SpellElement.NECROMANCY;
            case 5 -> SpellElement.EARTH;
            case 6 -> SpellElement.SORCERY;
            case 7 -> SpellElement.HEALING;
            default -> SpellElement.MAGIC;
        };
    }
}
