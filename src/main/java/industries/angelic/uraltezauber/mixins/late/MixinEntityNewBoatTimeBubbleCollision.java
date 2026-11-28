package industries.angelic.uraltezauber.mixins.late;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.uraltezauber.common.entity.EntityTimeBubble;

/** EFR bypasses canBePushed/noClip and treats area-query bounds as solid, repelling empty boats. */
@Mixin(targets = "ganymedes01.etfuturum.entities.EntityNewBoat")
public abstract class MixinEntityNewBoatTimeBubbleCollision {

    @Inject(method = "getCollisionBox", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$ignoreTimeFieldBounds(Entity other, CallbackInfoReturnable<AxisAlignedBB> callback) {
        if (other instanceof EntityTimeBubble) callback.setReturnValue(null);
    }

    @Inject(method = "applyEntityCollision", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$ignoreTimeFieldPush(Entity other, CallbackInfo callback) {
        if (other instanceof EntityTimeBubble) callback.cancel();
    }
}
