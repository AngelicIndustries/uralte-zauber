package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactItem;
import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactType;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;

import baubles.api.BaubleType;
import baubles.api.expanded.BaubleItemHelper;
import baubles.api.expanded.IBaubleExpanded;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Reusable Baubles Expanded-backed artefact item.
 */
public class ItemArtefact extends Item implements ArtefactItem, IBaubleExpanded {

    private final ArtefactType type;
    private final EnumRarity rarity;
    private final BooleanSupplier enabled;

    public ItemArtefact(String name, ArtefactType type, EnumRarity rarity, BooleanSupplier enabled) {
        this.type = Objects.requireNonNull(type, "type");
        this.rarity = Objects.requireNonNull(rarity, "rarity");
        this.enabled = Objects.requireNonNull(enabled, "enabled");
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber." + name);
        setTextureName("uraltezauber:" + name);
    }

    @Override
    public ArtefactType getArtefactType() {
        return type;
    }

    @Override
    public boolean isArtefactEnabled() {
        return enabled.getAsBoolean();
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return rarity;
    }

    @Override
    public boolean hasEffect(ItemStack stack, int pass) {
        return rarity == EnumRarity.epic;
    }

    @Override
    public BaubleType getBaubleType(ItemStack stack) {
        return type.getLegacyBaubleType();
    }

    @Override
    public String[] getBaubleTypes(ItemStack stack) {
        return new String[] { type.getBaubleSlotType() };
    }

    @Override
    public void onWornTick(ItemStack stack, EntityLivingBase wearer) {}

    @Override
    public void onEquipped(ItemStack stack, EntityLivingBase wearer) {}

    @Override
    public void onUnequipped(ItemStack stack, EntityLivingBase wearer) {}

    @Override
    public boolean canEquip(ItemStack stack, EntityLivingBase wearer) {
        return isArtefactEnabled();
    }

    @Override
    public boolean canUnequip(ItemStack stack, EntityLivingBase wearer) {
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        ItemStack result = isArtefactEnabled() ? BaubleItemHelper.onBaubleRightClick(stack, world, player) : stack;
        return result == stack ? PlayerHandCompat.markClientInteraction(stack, world.isRemote) : result;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List items) {
        if (isArtefactEnabled()) {
            items.add(new ItemStack(this));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.addAll(
            Minecraft.getMinecraft().fontRenderer.listFormattedStringToWidth(
                EnumChatFormatting.GRAY + StatCollector.translateToLocal(getUnlocalizedName() + ".desc"),
                240));
        BaubleItemHelper.addSlotInformation(tooltip, getBaubleTypes(stack));
        if (!isArtefactEnabled()) {
            tooltip.add(EnumChatFormatting.RED + StatCollector.translateToLocal("item.uraltezauber.artefact.disabled"));
        }
    }
}
