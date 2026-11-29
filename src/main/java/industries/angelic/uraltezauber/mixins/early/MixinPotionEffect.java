package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.potion.PotionEffect;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Preserves custom potion IDs 128-255 when vanilla's signed-byte packets are decoded. Only negative IDs are remapped,
 * so
 * the larger IDs a potion ID extender such as EndlessIDs allows pass through.
 */
@Mixin(PotionEffect.class)
public abstract class MixinPotionEffect {

    @Shadow
    private int potionID;

    @Inject(method = "<init>(IIIZ)V", at = @At("RETURN"))
    private void uraltezauber$decodeUnsignedPotionId(int id, int duration, int amplifier, boolean ambient,
        CallbackInfo callback) {
        if (id < 0) potionID = id & 0xff;
    }
}
