package org.fentanylsolutions.uraltezauber.common.effect;

import java.util.Collections;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.ISpecialArmor;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Permanent, explicitly removable curse with runtime sync and milk resistance. */
public final class PotionPermanentCurse extends PotionSynchronizedMagic {

    private final boolean undeath;

    public PotionPermanentCurse(int id, boolean undeath) {
        super(id, true, undeath ? 0x685c00 : 0x440055, undeath ? "curse_of_undeath" : "curse_of_enfeeblement");
        this.undeath = undeath;
        if (!undeath) func_111184_a(SharedMonsterAttributes.maxHealth, "2e8c378e-3d51-4ba1-b02c-591b5d968a05", -.2, 1);
    }

    @Override
    public double func_111183_a(int amplifier, net.minecraft.entity.ai.attributes.AttributeModifier modifier) {
        // High potency must not create a negative maximum health.
        return undeath ? super.func_111183_a(amplifier, modifier) : -Math.min(.95, .2 * (amplifier + 1));
    }

    @Override
    public void applyAttributesModifiersToEntity(EntityLivingBase entity, BaseAttributeMap map, int amplifier) {
        PotionEffect effect = entity.getActivePotionEffect(this);
        if (effect != null) effect.setCurativeItems(Collections.emptyList());
        super.applyAttributesModifiersToEntity(entity, map, amplifier);
        if (!undeath && entity.getHealth() > entity.getMaxHealth()) entity.setHealth(entity.getMaxHealth());
    }

    public static boolean isCurse(Potion potion) {
        return potion != null && (potion instanceof PotionPermanentCurse || potion == ModPotions.soulbinding);
    }

    public static PotionEffect effect(Potion potion, int strength) {
        PotionEffect effect = new PotionEffect(potion.id, Integer.MAX_VALUE, Math.max(0, Math.min(255, strength)));
        effect.setCurativeItems(Collections.emptyList());
        return effect;
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        var world = entity.worldObj;
        if (!undeath || world == null || world.isRemote || !world.isDaytime()) return;
        float brightness = entity.getBrightness(1);
        if (brightness <= .5F || world.rand.nextFloat() * 30 >= (brightness - .4F) * 2) return;
        int x = MathHelper.floor_double(entity.posX),
            y = MathHelper.floor_double(entity.boundingBox.minY + entity.getEyeHeight()),
            z = MathHelper.floor_double(entity.posZ);
        if (!world.blockExists(x, y, z) || !world.canBlockSeeTheSky(x, y, z)) return;
        ItemStack helmet = entity.getEquipmentInSlot(4);
        if (helmet == null) {
            entity.setFire(8);
            return;
        }
        if (helmet.isItemStackDamageable()) {
            int damage = world.rand.nextInt(2);
            if (helmet.getItem() instanceof ISpecialArmor armor)
                armor.damageArmor(entity, helmet, DamageSource.onFire, damage, 3);
            else helmet.setItemDamage(helmet.getItemDamage() + damage);
            if (helmet.stackSize <= 0 || helmet.getItemDamage() >= helmet.getMaxDamage()) {
                entity.renderBrokenItemStack(helmet);
                entity.setCurrentItemOrArmor(4, null);
            }
        }
    }

    @Override
    public boolean shouldRenderInvText(PotionEffect effect) {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        super.renderInventoryEffect(x, y, effect, mc);
        mc.fontRenderer
            .drawSplitString(net.minecraft.client.resources.I18n.format(getName()), x + 28, y + 6, 100, 0xbf00ee);
    }
}
