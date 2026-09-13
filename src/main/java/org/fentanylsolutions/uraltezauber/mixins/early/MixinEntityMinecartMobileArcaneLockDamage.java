package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.common.protection.MobileArcaneLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** EntityMinecart overrides Entity.attackEntityFrom, so guard the actual vanilla implementation. */
@Mixin(EntityMinecart.class)
public abstract class MixinEntityMinecartMobileArcaneLockDamage {

    @Inject(method = "attackEntityFrom", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$protectMobileChest(DamageSource source, float amount,
        CallbackInfoReturnable<Boolean> callback) {
        EntityMinecart target = (EntityMinecart) (Object) this;
        if (MobileArcaneLocks.supports(target) && !MobileArcaneLocks.canBreak(source, target))
            callback.setReturnValue(false);
    }
}
