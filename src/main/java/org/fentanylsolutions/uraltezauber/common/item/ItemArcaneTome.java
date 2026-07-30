package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.workbench.ArcaneTomeItem;

public final class ItemArcaneTome extends Item implements ArcaneTomeItem {

    ItemArcaneTome() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber.arcane_tome");
        setTextureName("uraltezauber:arcane_tome");
    }

    public ItemStack createStack(SpellTier targetTier) {
        if (targetTier == null || targetTier == SpellTier.NOVICE) {
            throw new IllegalArgumentException("An arcane tome must target apprentice tier or above");
        }
        return new ItemStack(this, 1, targetTier.ordinal());
    }

    @Override
    public SpellTier getTargetTier(ItemStack stack) {
        if (stack == null || stack.getItem() != this) {
            return null;
        }
        int metadata = stack.getItemDamage();
        return metadata > SpellTier.NOVICE.ordinal() && metadata < SpellTier.values().length
            ? SpellTier.values()[metadata]
            : null;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (SpellTier tier : SpellTier.values()) {
            if (tier != SpellTier.NOVICE) {
                list.add(createStack(tier));
            }
        }
    }

    @Override
    public boolean hasEffect(ItemStack stack, int pass) {
        return true;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        SpellTier tier = getTargetTier(stack);
        if (tier == null) {
            return EnumRarity.common;
        }
        return switch (tier) {
            case NOVICE -> EnumRarity.common;
            case APPRENTICE -> EnumRarity.uncommon;
            case ADVANCED -> EnumRarity.rare;
            case MASTER -> EnumRarity.epic;
        };
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        SpellTier targetTier = getTargetTier(stack);
        if (targetTier == null) {
            return;
        }
        SpellTier previousTier = SpellTier.values()[targetTier.ordinal() - 1];
        tooltip.add(formatting(targetTier) + tierName(targetTier));
        tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.arcane_tome.desc",
                formatting(previousTier) + tierName(previousTier) + EnumChatFormatting.GRAY,
                formatting(targetTier) + tierName(targetTier) + EnumChatFormatting.GRAY));
    }

    private static String tierName(SpellTier tier) {
        return StatCollector.translateToLocal("tier.uraltezauber." + tier.getSerializedName());
    }

    private static EnumChatFormatting formatting(SpellTier tier) {
        return switch (tier) {
            case NOVICE -> EnumChatFormatting.WHITE;
            case APPRENTICE -> EnumChatFormatting.AQUA;
            case ADVANCED -> EnumChatFormatting.DARK_BLUE;
            case MASTER -> EnumChatFormatting.DARK_PURPLE;
        };
    }
}
