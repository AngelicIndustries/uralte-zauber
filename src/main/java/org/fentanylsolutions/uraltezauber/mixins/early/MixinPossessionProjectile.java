package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;

import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicProjectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Ignore the physical muzzle body during launch without changing ownership, spawn data or damage attribution. */
@Mixin(EntityThrowable.class)
public abstract class MixinPossessionProjectile {

    @WrapOperation(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/projectile/EntityThrowable;getThrower()Lnet/minecraft/entity/EntityLivingBase;"))
    private EntityLivingBase uraltezauber$physicalLaunchBody(EntityThrowable projectile,
        Operation<EntityLivingBase> original) {
        if (projectile instanceof EntityMagicProjectile magic && magic.getLaunchBody() != null)
            return magic.getLaunchBody();
        return original.call(projectile);
    }
}
