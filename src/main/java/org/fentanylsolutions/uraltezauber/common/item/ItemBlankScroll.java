package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.workbench.ArcaneWorkbenchItem;

public final class ItemBlankScroll extends Item implements ArcaneWorkbenchItem {

    ItemBlankScroll() {
        setMaxStackSize(16);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber.blank_scroll");
        setTextureName("uraltezauber:blank_scroll");
    }

    @Override
    public int getWorkbenchSpellSlotCount(ItemStack stack) {
        return 1;
    }
}
