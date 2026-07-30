package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeItem;

public final class ItemWandUpgrade extends Item implements WandUpgradeItem {

    private final String name;
    private final ResourceLocation upgradeId;

    ItemWandUpgrade(String name, ResourceLocation upgradeId) {
        this.name = name;
        this.upgradeId = upgradeId;
        setMaxStackSize(64);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber." + name + "_upgrade");
        setTextureName("uraltezauber:upgrade_" + name);
    }

    @Override
    public ResourceLocation getWandUpgradeId(ItemStack stack) {
        return stack != null && stack.getItem() == this ? upgradeId : null;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.uncommon;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocal("item.uraltezauber." + name + "_upgrade.desc"));
        tooltip.add(
            EnumChatFormatting.DARK_GRAY
                + StatCollector.translateToLocal("item.uraltezauber.wand_upgrade.generic.desc"));
    }
}
