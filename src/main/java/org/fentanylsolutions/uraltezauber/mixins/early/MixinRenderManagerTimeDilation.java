package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;

import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;
import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Mixin(RenderManager.class)
public abstract class MixinRenderManagerTimeDilation {

    @WrapMethod(method = "renderEntityStatic")
    private boolean uraltezauber$smoothSlowStep(Entity entity, float partial, boolean hideDebug,
        Operation<Boolean> original) {
        return original.call(entity, TimeDilation.renderPartial(entity, partial), hideDebug);
    }
}
