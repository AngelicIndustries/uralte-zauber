package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLiving;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.common.effect.PotionParalysis;

/** Covers both 1.7 AI implementations without writing a persistent NoAI flag. */
@Mixin(EntityLiving.class)
public abstract class MixinEntityLivingParalysis {

    @Inject(method = { "updateAITasks", "updateEntityActionState" }, at = @At("HEAD"), cancellable = true)
    private void uraltezauber$pauseVoluntaryAi(CallbackInfo callback) {
        var living = (EntityLiving) (Object) this;
        if (PotionParalysis.active(living)) {
            PotionParalysis.clearInput(living);
            callback.cancel();
        }
    }
}
