package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.uraltezauber.client.render.DispelPreview;
import industries.angelic.uraltezauber.client.render.GreyPulse;

/** Pulses grey what a sneaking click would let go: a sustained spell's constructs and minions. */
@Mixin(RenderManager.class)
public abstract class MixinRenderManagerDispelPreview {

    @WrapOperation(
        method = "func_147939_a",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/Render;doRender(Lnet/minecraft/entity/Entity;DDDFF)V"))
    private void uraltezauber$pulse(Render render, Entity entity, double x, double y, double z, float yaw,
        float partial, Operation<Void> original) {
        float pulse = DispelPreview.pulse(entity);
        if (pulse <= 0) {
            original.call(render, entity, x, y, z, yaw, partial);
            return;
        }
        GreyPulse.begin(pulse);
        try {
            original.call(render, entity, x, y, z, yaw, partial);
        } finally {
            GreyPulse.end();
        }
    }
}
