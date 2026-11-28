package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.common.protection.MobileArcaneLocks;

/** EntityPlayer's displayGUIChest is overridden by EntityPlayerMP in 1.7.10. */
@Mixin(EntityPlayerMP.class)
public abstract class MixinEntityPlayerMPMobileArcaneLock {

    @Inject(method = "displayGUIChest", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$guardMobileChest(IInventory inventory, CallbackInfo callback) {
        EntityPlayerMP player = (EntityPlayerMP) (Object) this;
        if (inventory instanceof Entity entity && MobileArcaneLocks.supports(entity)
            && !MobileArcaneLocks.canAccess(player, entity)) {
            MobileArcaneLocks.denialPulse(entity);
            callback.cancel();
        }
    }
}
