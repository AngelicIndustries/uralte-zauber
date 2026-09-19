package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class MixinEntityPossession {

    @Inject(method = "mountEntity", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$noAutomaticBoarding(Entity vehicle, CallbackInfo ci) {
        // EFR boats and vanilla minecarts automatically collect mobs. Never let that steal the controls.
        // Null must remain allowed so an already seated body can be released normally.
        if (vehicle != null && Possession.controller((Entity) (Object) this) != null) ci.cancel();
    }

    @Inject(method = "moveEntity", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$suspendCaster(double x, double y, double z, CallbackInfo ci) {
        if ((Object) this instanceof EntityPlayer player && Possession.active(player)) {
            Possession.holdCaster(player);
            ci.cancel();
        }
    }
}
