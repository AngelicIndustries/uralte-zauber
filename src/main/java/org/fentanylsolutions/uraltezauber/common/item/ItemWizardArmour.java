package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.ISpecialArmor;

import org.fentanylsolutions.uraltezauber.api.mana.ManaStorageItem;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.workbench.ArcaneWorkbenchItem;
import org.fentanylsolutions.uraltezauber.client.render.ModelRobeArmour;
import org.fentanylsolutions.uraltezauber.client.render.ModelWizardArmour;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Silk wizard equipment. Damage spends its charge; depleted equipment never breaks. */
public final class ItemWizardArmour extends ItemArmor implements ManaStorageItem, ArcaneWorkbenchItem, ISpecialArmor {

    private final WizardArmourClass armourClass;
    private final SpellElement element;
    private final String armourTexture;

    ItemWizardArmour(int slot, String name) {
        this(slot, name, null);
    }

    ItemWizardArmour(int slot, String name, SpellElement element) {
        this(WizardArmourClass.WIZARD, slot, name, element);
    }

    ItemWizardArmour(WizardArmourClass armourClass, int slot, String name, SpellElement element) {
        // Use a vanilla base material without reflective enum injection. Class-specific capacity,
        // protection and enchantability are supplied below (Warlock holds more mana than silk).
        super(ArmorMaterial.CHAIN, 0, slot);
        setMaxDamage(armourClass.manaCapacity(slot));
        this.armourClass = armourClass;
        this.element = element == SpellElement.MAGIC ? null : element;
        String suffix = this.element == null ? "" : "_" + this.element.getSerializedName();
        armourTexture = "uraltezauber:textures/armor/" + armourClass
            .getId() + "_armor" + suffix + (slot == 2 ? "_legs" : "") + ".png";
        setCreativeTab(CreativeTabs.tabCombat);
        setUnlocalizedName("uraltezauber." + armourClass.getId() + "_" + name + suffix);
        setTextureName("uraltezauber:" + armourClass.getId() + "_" + name + suffix);
        setNoRepair();
    }

    public WizardArmourClass getArmourClass() {
        return armourClass;
    }

    /** Null denotes neutral clothing: no per-piece elemental discount (class set bonuses are independent). */
    public SpellElement getElement() {
        return element;
    }

    /** Availability only; keep registrations and the saved mana/NBT intact when a set is disabled. */
    public boolean isEnabled() {
        return armourClass.isEnabled(element);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List items) {
        if (isEnabled()) items.add(new ItemStack(this));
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
        return getMana(stack) > 0 ? armourClass.protection(armorType) : 0;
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
        return armourClass.getEnchantability();
    }

    @Override
    public int getWorkbenchSpellSlotCount(ItemStack stack) {
        return 0;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        String name = super.getItemStackDisplayName(stack);
        return element == null ? name : SpellTranslations.elementFormatting(element) + name;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        if (!isEnabled()) tooltip.add(
            EnumChatFormatting.YELLOW
                + StatCollector.translateToLocal("item.uraltezauber.wizard_armour.acquisition_disabled"));
        if (element != null) tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wizard_armour.elemental_discount",
                Math.round(armourClass.costReduction() * 100),
                StatCollector.translateToLocal("element.uraltezauber." + element.getSerializedName())));
        if (armourClass.cooldownReduction() > 0) tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wizard_armour.cooldown_discount",
                Math.round(armourClass.cooldownReduction() * 100)));
        if (armourClass == WizardArmourClass.SAGE) {
            tooltip.add(
                EnumChatFormatting.BLUE
                    + StatCollector.translateToLocal("item.uraltezauber.sage_armour.enchantability"));
            tooltip.add(
                EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                    element == null ? "item.uraltezauber.sage_armour.neutral_set_bonus"
                        : "item.uraltezauber.sage_armour.full_set_bonus",
                    Math.round(GameplayConfig.sageArmourSetCostReduction * 100)));
            tooltip.add(
                EnumChatFormatting.GRAY
                    + StatCollector.translateToLocal("item.uraltezauber.sage_armour.full_set_requirement"));
        }
        if (armourClass == WizardArmourClass.BATTLEMAGE && GameplayConfig.battlemageArmourWard) {
            tooltip.add(
                EnumChatFormatting.AQUA
                    + StatCollector.translateToLocal("item.uraltezauber.battlemage_armour.full_set_bonus"));
            tooltip.add(
                EnumChatFormatting.GRAY
                    + StatCollector.translateToLocal("item.uraltezauber.battlemage_armour.full_set_requirement"));
        }
        if (armourClass == WizardArmourClass.WARLOCK && GameplayConfig.warlockArmourSetSpeedBoost > 0) {
            tooltip.add(
                EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                    "item.uraltezauber.warlock_armour.full_set_bonus",
                    Math.round(GameplayConfig.warlockArmourSetSpeedBoost * 100)));
            tooltip.add(
                EnumChatFormatting.GRAY
                    + StatCollector.translateToLocal("item.uraltezauber.warlock_armour.full_set_requirement"));
        }
        tooltip.add(
            EnumChatFormatting.BLUE + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wizard_armour.mana",
                getMana(stack),
                getManaCapacity(stack)));
        tooltip
            .add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("item.uraltezauber.wizard_armour.recharge"));
        if (getMana(stack) == 0) tooltip.add(
            EnumChatFormatting.RED + StatCollector.translateToLocal(
                element == null && armourClass == WizardArmourClass.WIZARD ? "item.uraltezauber.wizard_armour.depleted"
                    : "item.uraltezauber.wizard_armour.elemental_depleted"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase wearer, ItemStack stack, int slot) {
        return slot == 2 ? null
            : armourClass.usesRobeModel() ? ModelRobeArmour.forSlot(wearer, slot)
                : ModelWizardArmour.forSlot(wearer, slot);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return armourTexture;
    }
}
