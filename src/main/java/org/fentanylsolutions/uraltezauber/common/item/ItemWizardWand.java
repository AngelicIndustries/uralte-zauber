package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;
import org.fentanylsolutions.uraltezauber.common.wand.WandProgression;
import org.fentanylsolutions.uraltezauber.common.world.SpellGlyphData;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

abstract class ItemWizardWand extends Item implements WandItem {

    ItemWizardWand(String name) {
        setMaxStackSize(1);
        setFull3D();
        setCreativeTab(CreativeTabs.tabTools);
        setUnlocalizedName("uraltezauber." + name + "_wand");
        setTextureName("uraltezauber:wand_" + name);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            if (SpellCasting.usesHeldWandLifecycle(stack)) {
                player.setItemInUse(stack, getMaxItemUseDuration(stack));
            }
            UralteZauberNetwork.requestHeldWandCast();
        }
        return stack;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        if (!player.worldObj.isRemote && player instanceof EntityPlayerMP serverPlayer) {
            SpellCasting.tickHeldWandCast(serverPlayer, stack);
        }
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        if (!world.isRemote && player instanceof EntityPlayerMP serverPlayer) {
            SpellCasting.stopHeldWandCast(serverPlayer);
        }
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.none;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72_000;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean isHeld) {
        if (!GameplayConfig.wandsMustBeHeldToDecrementCooldown || isHeld) {
            WandData.decrementCooldowns(stack, getManaCapacity(stack), getSpellSlotCount(stack));
        }
    }

    @Override
    public int getSpellSlotCount(ItemStack stack) {
        return GameplayConfig.baseWandSpellSlots;
    }

    @Override
    public abstract int getManaCapacity(ItemStack stack);

    @Override
    public abstract SpellTier getTier(ItemStack stack);

    @Override
    public ItemStack createTierUpgradeStack(ItemStack stack, SpellTier targetTier) {
        Item target = ModItems.getWand(targetTier);
        return target == null ? null : new ItemStack(target);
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
    public boolean hasEffect(ItemStack stack, int pass) {
        return WandProgression.isReadyToUpgrade(stack, this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        int capacity = getManaCapacity(stack);
        int slotCount = getSpellSlotCount(stack);
        tooltip.add(
            StatCollector
                .translateToLocalFormatted("item.uraltezauber.wand.mana", WandData.getMana(stack, capacity), capacity));
        net.minecraft.util.ResourceLocation selectedSpell = WandData.getSelectedSpell(stack, slotCount);
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wand.spell",
                SpellDiscovery.isVisibleTo(player, selectedSpell) ? SpellTranslations.displayName(selectedSpell)
                    : SpellGlyphData.getClientName(selectedSpell)));
        if (advanced) {
            tooltip.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "item.uraltezauber.wand.progression",
                    WandData.getProgression(stack),
                    WandProgression.requirementForNextTier(getTier(stack))));
        }
    }
}
