package industries.angelic.uraltezauber.mixins.late;

import net.minecraft.tileentity.TileEntityChest;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer;
import twilightforest.client.renderer.TileEntityTFChestRenderer;

/** Adds the common Arcane Lock overlay to Twilight Forest's custom chest renderer. */
@Mixin(value = TileEntityTFChestRenderer.class, remap = false)
public abstract class MixinTileEntityTFChestRendererArcaneSeal {

    @Inject(method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntityChest;DDDF)V", at = @At("TAIL"))
    private void uraltezauber$queueSeal(TileEntityChest chest, double x, double y, double z, float partial,
        CallbackInfo ci) {
        ArcaneLockSealRenderer.INSTANCE.enqueue(chest);
    }
}
