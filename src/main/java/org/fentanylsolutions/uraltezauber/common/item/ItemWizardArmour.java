package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.ISpecialArmor;

import org.fentanylsolutions.uraltezauber.api.mana.ManaStorageItem;
import org.fentanylsolutions.uraltezauber.api.workbench.ArcaneWorkbenchItem;
import org.fentanylsolutions.uraltezauber.client.render.ModelWizardArmour;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Neutral silk wizard equipment. Damage spends its charge; depleted equipment never breaks. */
public final class ItemWizardArmour extends ItemArmor implements ManaStorageItem, ArcaneWorkbenchItem, ISpecialArmor {

    // 1.7 order is head/chest/legs/feet, the reverse of the 1.12 material array.
    private static final int[] SILK_PROTECTION = { 2, 5, 4, 2 };

    ItemWizardArmour(int slot, String name) {
        // Chain uses the same 15x durability as silk. Actual protection and enchantability are
        // supplied below, without reflective enum injection (which breaks on unpatched modern JVMs).
        super(ArmorMaterial.CHAIN, 0, slot);
        setCreativeTab(CreativeTabs.tabCombat);
        setUnlocalizedName("uraltezauber.wizard_" + name);
        setTextureName("uraltezauber:wizard_" + name);
        setNoRepair();
    }

    @Override
    public int getManaCapacity(ItemStack stack) {
        return getMaxDamage(stack);
    }

    @Override
    public int getMana(ItemStack stack) {
        int capacity = getManaCapacity(stack);
        return capacity - Math.max(0, Math.min(capacity, getDamage(stack)));
    }

    @Override
    public void setMana(ItemStack stack, int mana) {
        super.setDamage(stack, getManaCapacity(stack) - Math.max(0, Math.min(getManaCapacity(stack), mana)));
    }

    @Override
    public void setDamage(ItemStack stack, int damage) {
        // Vanilla wear may consume mana; repair/anvil helpers may not replenish it or destroy the item.
        if (damage > getDamage(stack)) super.setDamage(stack, Math.min(getManaCapacity(stack), damage));
    }

    public int protection(ItemStack stack) {
        return getMana(stack) > 0 ? SILK_PROTECTION[armorType] : 0;
    }

    @Override
    public ArmorProperties getProperties(EntityLivingBase wearer, ItemStack stack, DamageSource source, double damage,
        int slot) {
        return new ArmorProperties(0, source.isUnblockable() ? 0 : protection(stack) / 25.0, Integer.MAX_VALUE);
    }

    @Override
    public int getArmorDisplay(EntityPlayer player, ItemStack stack, int slot) {
        return protection(stack);
    }

    @Override
    public void damageArmor(EntityLivingBase wearer, ItemStack stack, DamageSource source, int damage, int slot) {
        if (damage > 0 && !wearer.worldObj.isRemote) stack.damageItem(damage, wearer);
    }

    @Override
    public boolean getIsRepairable(ItemStack stack, ItemStack material) {
        return false;
    }

    @Override
    public int getItemEnchantability() {
        return 15;
    }

    @Override
    public int getWorkbenchSpellSlotCount(ItemStack stack) {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(
            EnumChatFormatting.BLUE + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wizard_armour.mana",
                getMana(stack),
                getManaCapacity(stack)));
        tooltip
            .add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("item.uraltezauber.wizard_armour.recharge"));
        if (getMana(stack) == 0) tooltip
            .add(EnumChatFormatting.RED + StatCollector.translateToLocal("item.uraltezauber.wizard_armour.depleted"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase wearer, ItemStack stack, int slot) {
        return slot == 2 ? null : ModelWizardArmour.forSlot(wearer, slot);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "uraltezauber:textures/armor/wizard_armor" + (armorType == 2 ? "_legs" : "") + ".png";
    }
}
