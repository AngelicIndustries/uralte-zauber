package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.fentanylsolutions.uraltezauber.common.protection.ArcaneLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Backport of the one persistent custom tile-data field this spell needs. */
@Mixin(TileEntity.class)
public abstract class MixinTileEntityArcaneLock {

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void uraltezauber$readLock(NBTTagCompound tag, CallbackInfo ci) {
        ArcaneLocks.read((TileEntity) (Object) this, tag);
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void uraltezauber$writeLock(NBTTagCompound tag, CallbackInfo ci) {
        ArcaneLocks.write((TileEntity) (Object) this, tag);
    }

    @Inject(method = "invalidate", at = @At("HEAD"))
    private void uraltezauber$invalidateLock(CallbackInfo ci) {
        ArcaneLocks.tileInvalidated((TileEntity) (Object) this);
    }
}
