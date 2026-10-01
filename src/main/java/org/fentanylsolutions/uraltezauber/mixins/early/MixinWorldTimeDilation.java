package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(World.class)
public abstract class MixinWorldTimeDilation {

    @Inject(method = "updateEntities", at = @At("HEAD"))
    private void uraltezauber$timeFields(CallbackInfo ci) {
        TimeDilation.begin((World) (Object) this);
    }

    @Inject(method = "updateEntityWithOptionalForce", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$timeStep(Entity entity, boolean force, CallbackInfo ci) {
        if (force && TimeDilation.skip(entity)) ci.cancel();
    }

    @Inject(method = "updateEntityWithOptionalForce", at = @At("RETURN"))
    private void uraltezauber$trackSlowStep(Entity entity, boolean force, CallbackInfo ci) {
        if (force) TimeDilation.afterStep(entity);
    }
}
