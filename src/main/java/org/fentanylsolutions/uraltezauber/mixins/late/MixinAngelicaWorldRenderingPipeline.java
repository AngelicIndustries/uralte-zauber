package org.fentanylsolutions.uraltezauber.mixins.late;

import net.coderbot.iris.layer.GbufferPrograms;
import net.coderbot.iris.pipeline.DeferredWorldRenderingPipeline;

import org.fentanylsolutions.uraltezauber.client.render.SpectralItemEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws deferred third-person spectral items while Angelica's entity depth precedes its final composite. */
@Mixin(value = DeferredWorldRenderingPipeline.class, remap = false)
public abstract class MixinAngelicaWorldRenderingPipeline {

    @Inject(method = "finalizeLevelRendering", at = @At("HEAD"))
    private void uraltezauber$renderSpectralItemsBeforeFinalComposite(CallbackInfo callback) {
        if (!SpectralItemEffects.hasDeferredWorldItems()) {
            return;
        }
        GbufferPrograms.beginEntities();
        try {
            SpectralItemEffects.renderAngelicaDeferredItems();
        } finally {
            GbufferPrograms.endEntities();
        }
    }
}
