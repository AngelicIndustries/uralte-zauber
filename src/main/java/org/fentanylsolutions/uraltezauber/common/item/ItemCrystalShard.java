package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.mana.ManaSourceItem;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ItemCrystalShard extends Item implements ManaSourceItem {

    ItemCrystalShard() {
        setCreativeTab(CreativeTabs.tabMaterials);
        setUnlocalizedName("uraltezauber.crystal_shard");
        setTextureName("uraltezauber:crystal_shard");
    }

    @Override
    public int getManaValue(ItemStack stack) {
        return GameplayConfig.manaPerCrystalShard;
    }
}
