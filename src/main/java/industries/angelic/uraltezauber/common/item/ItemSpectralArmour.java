package industries.angelic.uraltezauber.common.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.item.ConjuredItem;
import industries.angelic.uraltezauber.api.item.ConjuredItemData;

/** Iron-strength spectral equipment; shared conjured-item handler ticks every inventory and cursor. */
public final class ItemSpectralArmour extends ItemArmor
    implements ConjuredItem, net.minecraftforge.common.ISpecialArmor {

    public static final int DEFAULT_LIFETIME = 1800;
    /** The most a piece's protection grows with potency: a full set then stops 88% of a blow. */
    public static final double MAX_POTENCY = 22.0 / 15;

    ItemSpectralArmour(int type, String name) {
        super(ArmorMaterial.IRON, 0, type);
        setCreativeTab(null);
        setMaxDamage(DEFAULT_LIFETIME);
        setUnlocalizedName("uraltezauber.spectral_" + name);
        setTextureName("uraltezauber:spectral_" + name);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return ConjuredItemData.getDuration(stack, DEFAULT_LIFETIME);
    }

    @Override
    public void onUpdate(ItemStack stack, net.minecraft.world.World world, Entity entity, int slot, boolean held) {
        if (!world.isRemote) ConjuredItemData.ensureInitialized(stack, world.getTotalWorldTime(), DEFAULT_LIFETIME);
    }

    @Override
    public void onArmorTick(net.minecraft.world.World world, EntityPlayer player, ItemStack stack) {
        onUpdate(stack, world, player, 0, false);
    }

    @Override
    public ArmorProperties getProperties(net.minecraft.entity.EntityLivingBase entity, ItemStack stack,
        net.minecraft.util.DamageSource source, double damage, int slot) {
        return new ArmorProperties(0, source.isUnblockable() ? 0 : protection(stack) / 25, Integer.MAX_VALUE);
    }

    @Override
    public int getArmorDisplay(EntityPlayer player, ItemStack stack, int slot) {
        return (int) Math.round(protection(stack));
    }

    /** Armour points this piece gives: an iron piece's, grown with the potency it was conjured with. */
    public double protection(ItemStack stack) {
        return damageReduceAmount * Math.max(0, Math.min(MAX_POTENCY, ConjuredItemData.getPotency(stack)));
    }

    @Override
    public void damageArmor(net.minecraft.entity.EntityLivingBase entity, ItemStack stack,
        net.minecraft.util.DamageSource source, int damage, int slot) {
        if (!entity.worldObj.isRemote) {
            ConjuredItemData.ensureInitialized(stack, entity.worldObj.getTotalWorldTime(), DEFAULT_LIFETIME);
            ConjuredItemData.addUsage(stack, damage);
        }
    }

    @Override
    public boolean getIsRepairable(ItemStack stack, ItemStack material) {
        return false;
    }

    @Override
    public int getItemEnchantability() {
        return 0;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack stack, EntityPlayer player) {
        return false;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.common;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return true;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "uraltezauber:textures/armor/spectral_armor" + (armorType == 2 ? "_legs" : "") + ".png";
    }
}
