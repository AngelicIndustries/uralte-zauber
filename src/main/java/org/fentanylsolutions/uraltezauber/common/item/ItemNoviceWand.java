package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemNoviceWand extends Item implements WandItem {

    ItemNoviceWand() {
        setMaxStackSize(1);
        setFull3D();
        setCreativeTab(CreativeTabs.tabTools);
        setUnlocalizedName("uraltezauber.novice_wand");
        setTextureName("uraltezauber:wand_novice");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            UralteZauberNetwork.requestHeldWandCast();
        }
        return stack;
    }

    @Override
    public int getManaCapacity(ItemStack stack) {
        return GameplayConfig.noviceWandManaCapacity;
    }

    @Override
    public int getSpellSlotCount(ItemStack stack) {
        return GameplayConfig.baseWandSpellSlots;
    }

    @Override
    public SpellTier getTier(ItemStack stack) {
        return SpellTier.NOVICE;
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return WandData.getMana(stack, getManaCapacity(stack)) < getManaCapacity(stack);
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        int capacity = getManaCapacity(stack);
        return 1 - (double) WandData.getMana(stack, capacity) / capacity;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        int capacity = getManaCapacity(stack);
        int slotCount = getSpellSlotCount(stack);
        tooltip.add(
            StatCollector
                .translateToLocalFormatted("item.uraltezauber.wand.mana", WandData.getMana(stack, capacity), capacity));
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wand.spell",
                SpellTranslations.displayName(WandData.getSelectedSpell(stack, slotCount))));
    }
}
