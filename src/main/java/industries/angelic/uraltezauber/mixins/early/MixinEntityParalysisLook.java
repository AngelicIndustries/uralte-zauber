package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.common.effect.PotionParalysis;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;

/** Ignore mouse deltas without snapping the camera to yaw zero or changing the saved pose. */
@Mixin(value = Entity.class, priority = 1100)
public abstract class MixinEntityParalysisLook {

    @Inject(method = "setAngles", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$blockMouseLook(float yaw, float pitch, CallbackInfo callback) {
        Entity entity = (Entity) (Object) this;
        if (PotionParalysis.active(entity)
            || entity instanceof EntityPlayer player && FrozenEntityState.isFrozen(player)) callback.cancel();
    }
}
