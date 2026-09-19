package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBasePossession
    implements org.fentanylsolutions.uraltezauber.mixininterfaces.IPossessionJump {

    @org.spongepowered.asm.mixin.gen.Invoker("jump")
    public abstract void uraltezauber$possessionJump();

    @WrapOperation(
        method = "onLivingUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isMovementBlocked()Z"))
    private boolean uraltezauber$ignoreNativeMountInputBlock(EntityLivingBase entity, Operation<Boolean> original) {
        if (Possession.controller(entity) == null) return original.call(entity);
        return !entity.isEntityAlive()
            || org.fentanylsolutions.uraltezauber.common.effect.PotionParalysis.active(entity)
            || org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState.isFrozen(entity);
    }

    @WrapOperation(
        method = "onLivingUpdate",
        at = { @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;updateAITasks()V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;updateEntityActionState()V") })
    private void uraltezauber$controllerAi(EntityLivingBase entity, Operation<Void> original) {
        if (!Possession.controlAi(entity)) original.call(entity);
    }

    @WrapOperation(
        method = "onLivingUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;moveEntityWithHeading(FF)V"))
    private void uraltezauber$controllerTravel(EntityLivingBase entity, float strafe, float forward,
        Operation<Void> original) {
        if (!Possession.travel(entity)) original.call(entity, strafe, forward);
    }

    @WrapMethod(method = "damageEntity")
    private void uraltezauber$shareRealDamage(DamageSource source, float amount, Operation<Void> original) {
        var living = (EntityLivingBase) (Object) this;
        float before = living.getHealth();
        original.call(source, amount);
        Possession.damaged(living, before);
    }

    @Inject(method = "canBePushed", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$bodyOnlyHitbox(CallbackInfoReturnable<Boolean> ci) {
        if (Possession.active((EntityLivingBase) (Object) this)) ci.setReturnValue(false);
    }
}
