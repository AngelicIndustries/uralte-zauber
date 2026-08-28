package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes an Ice Statue's preserved entity bounds obstruct movement like the official solid statue. */
@Mixin(Entity.class)
public abstract class MixinEntityFrozenCollision {

    @Inject(method = "getBoundingBox", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$useFrozenBounds(CallbackInfoReturnable<AxisAlignedBB> callback) {
        AxisAlignedBB collision = FrozenEntityState.solidCollisionBox((Entity) (Object) this);
        if (collision != null) {
            callback.setReturnValue(collision);
        }
    }
}
