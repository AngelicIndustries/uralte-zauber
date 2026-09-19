package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MovementInput;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Raw controls go to possession; the suspended caster must not sprint, jump or toggle flight from them. */
@Mixin(EntityPlayerSP.class)
public abstract class MixinPossessionPlayerInput {

    @WrapOperation(
        method = "onLivingUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/MovementInput;updatePlayerMoveState()V"))
    private void uraltezauber$consumeOnlyMobMovement(MovementInput input, Operation<Void> original) {
        original.call(input);
        var player = (EntityPlayerSP) (Object) this;
        if (!Possession.active(player)) return;
        input.moveForward = input.moveStrafe = 0;
        input.jump = input.sneak = false;
        if (player.isSprinting()) player.setSprinting(false);
    }
}
