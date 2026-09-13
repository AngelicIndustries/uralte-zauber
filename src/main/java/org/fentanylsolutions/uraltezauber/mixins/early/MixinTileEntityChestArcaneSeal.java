package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.renderer.tileentity.TileEntityChestRenderer;
import net.minecraft.tileentity.TileEntityChest;

import org.fentanylsolutions.uraltezauber.client.render.ArcaneLockSealRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TileEntityChestRenderer.class)
public abstract class MixinTileEntityChestArcaneSeal {

    @Inject(method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntityChest;DDDF)V", at = @At("TAIL"))
    private void uraltezauber$queueSeal(TileEntityChest chest, double x, double y, double z, float partial,
        CallbackInfo ci) {
        ArcaneLockSealRenderer.INSTANCE.enqueue(chest);
    }
}
