package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.common.magic.SustainedParts;

/** Hands an effect a sustained cast gives to that cast, so that it lasts while paid and goes when let go. */
@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBaseSustainedEffects {

    @Inject(method = "addPotionEffect", at = @At("RETURN"))
    private void uraltezauber$claimSustainedEffect(PotionEffect effect, CallbackInfo callback) {
        SustainedParts.claimEffect((EntityLivingBase) (Object) this, effect);
    }
}
