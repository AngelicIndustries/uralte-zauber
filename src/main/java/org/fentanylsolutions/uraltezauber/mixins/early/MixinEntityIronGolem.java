package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.monster.EntityIronGolem;

import org.fentanylsolutions.uraltezauber.mixininterfaces.ITelekineticIronGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityIronGolem.class)
public abstract class MixinEntityIronGolem implements ITelekineticIronGolem {

    private static final byte CLEAR_HELD_POPPY_STATUS = 30;

    @Shadow
    private int holdRoseTick;

    @Override
    public void uraltezauber$dropHeldPoppy() {
        uraltezauber$clearHeldPoppy();
    }

    @Inject(method = "setHoldingRose", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$correctFalseHoldingRoseStatus(boolean holdingPoppy, CallbackInfo callback) {
        if (!holdingPoppy) {
            uraltezauber$clearHeldPoppy();
            callback.cancel();
        }
    }

    @Inject(method = "handleHealthUpdate", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$clearHeldPoppy(byte status, CallbackInfo callback) {
        if (status == CLEAR_HELD_POPPY_STATUS) {
            holdRoseTick = 0;
            callback.cancel();
        }
    }

    private void uraltezauber$clearHeldPoppy() {
        holdRoseTick = 0;
        EntityIronGolem golem = (EntityIronGolem) (Object) this;
        if (!golem.worldObj.isRemote) {
            golem.worldObj.setEntityState(golem, CLEAR_HELD_POPPY_STATUS);
        }
    }
}
