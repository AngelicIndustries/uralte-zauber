package org.fentanylsolutions.uraltezauber.common.item;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.item.ConjuredItem;
import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.client.render.SpectralItemEffects;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import com.google.common.collect.Multimap;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Wizardry's temporary potency-scaled axe, rendered as a cyan spectral weapon. */
public final class ItemFrostAxe extends ItemAxe implements ConjuredItem {

    public static final int DEFAULT_LIFETIME = 1200;
    public static final int TRANSITION_TICKS = 8;
    public static final double DEFAULT_ATTACK_DAMAGE = 8;

    private static final UUID DAMAGE_MODIFIER = UUID.fromString("f9fe5598-9f58-44f8-ad8a-f9c36e7f2fb3");

    @SideOnly(Side.CLIENT)
    private IIcon[] transitionIcons;

    ItemFrostAxe() {
        super(Item.ToolMaterial.IRON);
        setMaxDamage(DEFAULT_LIFETIME);
        setCreativeTab(null);
        setUnlocalizedName("uraltezauber.frost_axe");
        setTextureName("uraltezauber:frost_axe");
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return ConjuredItemData.getDuration(stack, DEFAULT_LIFETIME);
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!ConjuredItemData.isInitialized(stack) && !world.isRemote) {
            ConjuredItemData.ensureInitialized(stack, world.getTotalWorldTime(), DEFAULT_LIFETIME);
        }
        if (!ConjuredItemData.isInitialized(stack)) {
            return;
        }
        if (world.isRemote) {
            stack.setItemDamage(
                ConjuredItemData.getConsumedLifetime(stack, world.getTotalWorldTime(), DEFAULT_LIFETIME));
        }
        if (!world.isRemote && ConjuredItemData.hasExpired(stack, world.getTotalWorldTime(), DEFAULT_LIFETIME)) {
            expire(stack, entity, slot);
        }
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        if (!attacker.worldObj.isRemote) {
            int duration = SpellDataManager.current()
                .require(SpellIds.FROST_AXE)
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION);
            int strength = SpellDataManager.current()
                .require(SpellIds.FROST_AXE)
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH);
            applyFrost(target, duration, strength);
            spawnHitSnow(target);
        }
        return false;
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, World world, Block block, int x, int y, int z,
        EntityLivingBase entity) {
        if (!world.isRemote && block.getBlockHardness(world, x, y, z) != 0) {
            ConjuredItemData.addUsage(stack, 1);
        }
        return true;
    }

    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(ItemStack stack) {
        Multimap<String, AttributeModifier> modifiers = super.getAttributeModifiers(stack);
        String attribute = SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName();
        modifiers.removeAll(attribute);
        modifiers.put(
            attribute,
            new AttributeModifier(
                DAMAGE_MODIFIER,
                "Frost axe potency",
                configuredAttackDamage() * ConjuredItemData.getPotency(stack),
                0));
        return modifiers;
    }

    private static double configuredAttackDamage() {
        try {
            return SpellDataManager.current()
                .require(SpellIds.FROST_AXE)
                .getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE);
        } catch (IllegalStateException ignored) {
            return DEFAULT_ATTACK_DAMAGE;
        }
    }

    static boolean applyFrost(EntityLivingBase target, int duration, int strength) {
        if (duration <= 0 || strength < 0
            || ModPotions.frost == null
            || SpellDamage.isImmune(SpellDamageType.FROST, target)) {
            return false;
        }
        target.addPotionEffect(new PotionEffect(ModPotions.frost.id, duration, strength));
        return true;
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
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return !SpectralItemEffects.suppressesVanillaGlint(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        super.registerIcons(register);
        transitionIcons = new IIcon[TRANSITION_TICKS];
        for (int frame = 0; frame < TRANSITION_TICKS; frame++) {
            transitionIcons[frame] = register.registerIcon("uraltezauber:frost_axe_conjuring_" + frame);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        return getAnimatedIcon(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getAnimatedIcon(stack);
    }

    @SideOnly(Side.CLIENT)
    private IIcon getAnimatedIcon(ItemStack stack) {
        int frame = ConjuredItemData.getAnimationFrame(stack.getItemDamage(), getMaxDamage(stack), TRANSITION_TICKS);
        return frame < 0 || transitionIcons == null ? itemIcon : transitionIcons[frame];
    }

    private static void spawnHitSnow(EntityLivingBase target) {
        if (!(target.worldObj instanceof WorldServer server)) {
            return;
        }
        double height = Math.max(target.boundingBox.maxY - target.boundingBox.minY, target.height);
        server.func_147487_a(
            "snowshovel",
            target.posX,
            target.boundingBox.minY + height * 0.5,
            target.posZ,
            16,
            Math.max(0.2, target.width * 0.45),
            Math.max(0.25, height * 0.4),
            Math.max(0.2, target.width * 0.45),
            0.025);
    }

    private static void expire(ItemStack stack, Entity entity, int slot) {
        stack.stackSize = 0;
        if (entity instanceof EntityPlayer player && slot >= 0
            && slot < player.inventory.mainInventory.length
            && player.inventory.mainInventory[slot] == stack) {
            player.inventory.mainInventory[slot] = null;
            player.inventory.markDirty();
        }
    }
}
