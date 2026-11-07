package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.common.item.AmuletEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.7 has no PotionApplicableEvent; intercept the common application gate instead. */
@Mixin(EntityLivingBase.class)
public abstract class MixinAmuletPotionImmunity {

    @Inject(method = "isPotionApplicable", at = @At("HEAD"), cancellable = true)
    private void rejectImmuneEffect(PotionEffect effect, CallbackInfoReturnable<Boolean> result) {
        if (AmuletEffects.blocksPotion((EntityLivingBase) (Object) this, effect.getPotionID()))
            result.setReturnValue(false);
    }
}
