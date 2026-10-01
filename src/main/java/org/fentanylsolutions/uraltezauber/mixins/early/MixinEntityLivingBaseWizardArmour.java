package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

/** Forge applies ISpecialArmor only to players in 1.7. Supply the equivalent mana gate/wear for vanilla mobs. */
@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBaseWizardArmour {

    @ModifyExpressionValue(
        method = "getTotalArmorValue",
        at = @At(value = "FIELD", target = "Lnet/minecraft/item/ItemArmor;damageReduceAmount:I"))
    private int uraltezauber$chargedArmourOnly(int original, @Local ItemStack stack) {
        return stack.getItem() instanceof ItemWizardArmour armour ? armour.protection(stack) : original;
    }

    @Inject(method = "damageArmor", at = @At("HEAD"))
    private void uraltezauber$spendMobArmourMana(float damage, CallbackInfo ci) {
        EntityLivingBase wearer = (EntityLivingBase) (Object) this;
        if (wearer instanceof EntityPlayer || wearer.worldObj.isRemote || damage <= 0) return;
        int wear = Math.max(1, (int) (damage / 4));
        for (int slot = 1; slot <= 4; slot++) {
            ItemStack stack = wearer.getEquipmentInSlot(slot);
            if (stack != null && stack.getItem() instanceof ItemWizardArmour) stack.damageItem(wear, wearer);
        }
    }
}
