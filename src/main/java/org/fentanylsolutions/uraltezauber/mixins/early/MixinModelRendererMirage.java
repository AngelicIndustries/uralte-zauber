package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.model.ModelRenderer;

import org.fentanylsolutions.uraltezauber.client.render.MirageModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Do not intercept display-list calls: Angelica already redirects those for its model cache. */
@Mixin(ModelRenderer.class)
public abstract class MixinModelRendererMirage {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$wave(float scale, CallbackInfo ci) {
        if (MirageModel.render((ModelRenderer) (Object) this, scale, false)) ci.cancel();
    }

    @Inject(method = "renderWithRotation", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$waveRotated(float scale, CallbackInfo ci) {
        if (MirageModel.render((ModelRenderer) (Object) this, scale, true)) ci.cancel();
    }
}
