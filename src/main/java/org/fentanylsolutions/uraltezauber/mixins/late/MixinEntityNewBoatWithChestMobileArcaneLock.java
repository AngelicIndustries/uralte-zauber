package org.fentanylsolutions.uraltezauber.mixins.late;

import org.fentanylsolutions.uraltezauber.common.protection.MobileArcaneLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Optional EFR hook; register only when Et Futurum Requiem is present. */
@Mixin(targets = "ganymedes01.etfuturum.entities.EntityNewBoatWithChest")
public abstract class MixinEntityNewBoatWithChestMobileArcaneLock {

    @Inject(method = "openInventory", at = @At("TAIL"))
    private void uraltezauber$mobileOpen(CallbackInfo callback) {
        MobileArcaneLocks.inventoryOpened((net.minecraft.inventory.IInventory) (Object) this);
    }

    @Inject(method = "closeInventory", at = @At("TAIL"))
    private void uraltezauber$mobileClose(CallbackInfo callback) {
        MobileArcaneLocks.inventoryClosed((net.minecraft.inventory.IInventory) (Object) this);
    }
}
