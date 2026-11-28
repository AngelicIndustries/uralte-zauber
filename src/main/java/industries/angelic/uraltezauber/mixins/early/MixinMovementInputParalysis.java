package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MovementInput;
import net.minecraft.util.MovementInputFromOptions;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.common.effect.PotionParalysis;

@Mixin(MovementInputFromOptions.class)
public abstract class MixinMovementInputParalysis {

    @Inject(method = "updatePlayerMoveState", at = @At("RETURN"))
    private void uraltezauber$blockMovementKeys(CallbackInfo callback) {
        if (PotionParalysis.active(Minecraft.getMinecraft().thePlayer)) {
            var input = (MovementInput) (Object) this;
            input.moveForward = input.moveStrafe = 0;
            input.jump = input.sneak = false;
        }
    }
}
