package industries.angelic.uraltezauber.mixins.late;

import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import ganymedes01.etfuturum.entities.EntityNewBoat;
import industries.angelic.uraltezauber.common.protection.MobileArcaneLocks;

/** Optional EFR damage guard; EntityNewBoat overrides Entity.attackEntityFrom. */
@Mixin(EntityNewBoat.class)
public abstract class MixinEntityNewBoatWithChestMobileArcaneLockDamage {

    @Inject(method = "attackEntityFrom", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$protectMobileChest(DamageSource source, float amount,
        CallbackInfoReturnable<Boolean> callback) {
        net.minecraft.entity.Entity target = (net.minecraft.entity.Entity) (Object) this;
        if (MobileArcaneLocks.supports(target) && !MobileArcaneLocks.canBreak(source, target))
            callback.setReturnValue(false);
    }
}
