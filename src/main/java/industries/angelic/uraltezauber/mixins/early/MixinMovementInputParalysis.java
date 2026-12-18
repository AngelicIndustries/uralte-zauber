package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MovementInput;
import net.minecraft.util.MovementInputFromOptions;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.common.effect.PotionParalysis;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;

@Mixin(MovementInputFromOptions.class)
public abstract class MixinMovementInputParalysis {

    @Inject(method = "updatePlayerMoveState", at = @At("RETURN"))
    private void uraltezauber$blockMovementKeys(CallbackInfo callback) {
        var player = Minecraft.getMinecraft().thePlayer;
        if (PotionParalysis.active(player) || FrozenEntityState.isFrozen(player)) {
            var input = (MovementInput) (Object) this;
            input.moveForward = input.moveStrafe = 0;
            input.jump = input.sneak = false;
        }
    }
}
