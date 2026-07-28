package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.mana.ManaSourceItem;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemMagicCrystal extends Item implements ManaSourceItem {

    ItemMagicCrystal() {
        setCreativeTab(CreativeTabs.tabMaterials);
        setUnlocalizedName("uraltezauber.magic_crystal");
        setTextureName("uraltezauber:magic_crystal");
    }

    @Override
    public int getManaValue(ItemStack stack) {
        return GameplayConfig.manaPerMagicCrystal;
    }
}
