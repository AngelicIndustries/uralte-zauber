package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.uraltezauber.common.effect.PotionMagicEffect;

/**
 * Preserves potion IDs 128-255 in vanilla signed-byte packets and saves.
 * Leave larger IDs handled by extenders such as EndlessIDs alone.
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

    // Vanilla rejects negative IDs before reaching the constructor. Only recover UZ effects it skipped.
    @Inject(method = "readCustomPotionEffectFromNBT", at = @At("RETURN"), cancellable = true)
    private static void uraltezauber$restoreSavedEffect(NBTTagCompound tag,
        CallbackInfoReturnable<PotionEffect> result) {
        if (result.getReturnValue() != null || !tag.hasKey("Id", 1)) return;
        int id = tag.getByte("Id") & 0xff;
        if (id < 128 || id >= Potion.potionTypes.length || !(Potion.potionTypes[id] instanceof PotionMagicEffect))
            return;
        result.setReturnValue(
            new PotionEffect(id, tag.getInteger("Duration"), tag.getByte("Amplifier"), tag.getBoolean("Ambient")));
    }
}
