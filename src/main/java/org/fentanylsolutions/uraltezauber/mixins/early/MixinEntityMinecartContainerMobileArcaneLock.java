package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.item.EntityMinecartContainer;

import org.fentanylsolutions.uraltezauber.common.protection.MobileArcaneLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emits mobile lock visual actions for the vanilla minecart container lifecycle. */
@Mixin(EntityMinecartContainer.class)
public abstract class MixinEntityMinecartContainerMobileArcaneLock {

    @Inject(method = "openInventory", at = @At("TAIL"))
    private void uraltezauber$mobileOpen(CallbackInfo callback) {
        MobileArcaneLocks.inventoryOpened((net.minecraft.inventory.IInventory) (Object) this);
    }

    @Inject(method = "closeInventory", at = @At("TAIL"))
    private void uraltezauber$mobileClose(CallbackInfo callback) {
        MobileArcaneLocks.inventoryClosed((net.minecraft.inventory.IInventory) (Object) this);
    }
}
