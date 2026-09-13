package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** The illusion may remain in view when the real collision body is outside the frustum. */
@Mixin(RenderGlobal.class)
public abstract class MixinRenderGlobalMirageBounds {

    @WrapOperation(
        method = "renderEntities",
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;ignoreFrustumCheck:Z"))
    private boolean uraltezauber$includeVisibleIllusions(Entity entity, Operation<Boolean> original) {
        return original.call(entity) || entity instanceof EntityLivingBase living && ModPotions.mirage != null
            && living.isPotionActive(ModPotions.mirage);
    }
}
