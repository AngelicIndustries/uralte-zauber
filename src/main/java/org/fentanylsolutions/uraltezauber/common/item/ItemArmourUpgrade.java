package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Class-upgrade ingredient shared by the workbench and recipe previews. */
public final class ItemArmourUpgrade extends Item {

    private final WizardArmourClass targetClass;

    ItemArmourUpgrade(String name, WizardArmourClass targetClass) {
        this.targetClass = targetClass;
        setUnlocalizedName("uraltezauber." + name);
        setTextureName("uraltezauber:" + name);
        setCreativeTab(CreativeTabs.tabMisc);
    }

    public WizardArmourClass getTargetClass() {
        return targetClass;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.epic;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.armour_upgrade.description",
                StatCollector.translateToLocal("item.uraltezauber." + targetClass.getId() + "_armour.class")));
        tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocal("item.uraltezauber.armour_upgrade.workbench"));
    }
}
