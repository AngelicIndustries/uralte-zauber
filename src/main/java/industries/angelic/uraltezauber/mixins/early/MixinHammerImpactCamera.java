package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.renderer.EntityRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.client.render.HammerImpactShake;

/** Vanilla and shader hand renderers both use this camera transform; no player-angle mutation. */
@Mixin(EntityRenderer.class)
public abstract class MixinHammerImpactCamera {

    @Inject(method = "hurtCameraEffect", at = @At("HEAD"))
    private void uraltezauber$hammerImpact(float partial, CallbackInfo ci) {
        HammerImpactShake.applyCamera(partial);
    }
}
