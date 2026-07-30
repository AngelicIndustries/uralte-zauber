package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.mana.ManaSourceItem;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemGrandCrystal extends Item implements ManaSourceItem {

    ItemGrandCrystal() {
        setCreativeTab(CreativeTabs.tabMaterials);
        setUnlocalizedName("uraltezauber.grand_crystal");
        setTextureName("uraltezauber:grand_crystal");
    }

    @Override
    public int getManaValue(ItemStack stack) {
        return GameplayConfig.manaPerGrandCrystal;
    }
}
