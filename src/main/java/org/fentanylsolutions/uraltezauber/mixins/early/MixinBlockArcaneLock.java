package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.world.IBlockAccess;

import org.fentanylsolutions.uraltezauber.common.protection.ArcaneLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class MixinBlockArcaneLock {

    @Inject(method = "canEntityDestroy", at = @At("HEAD"), cancellable = true, remap = false)
    private void uraltezauber$protectLockedTile(IBlockAccess world, int x, int y, int z, Entity entity,
        CallbackInfoReturnable<Boolean> cir) {
        if (ArcaneLocks.isLocked(world, x, y, z)) cir.setReturnValue(false);
    }
}
