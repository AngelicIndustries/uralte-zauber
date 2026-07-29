package org.fentanylsolutions.uraltezauber.mixins.early;

import java.util.Arrays;

import net.minecraft.potion.Potion;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps custom effect IDs usable without requiring a separate potion-array
 * extender. This coexists with Hodgepodge by doing nothing when another coremod
 * has already expanded the array.
 */
@Mixin(Potion.class)
public abstract class MixinPotion {

    private static final int REQUIRED_CAPACITY = 256;

    @Mutable
    @Shadow
    @Final
    public static Potion[] potionTypes;

    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void uraltezauber$expandPotionTypes(CallbackInfo callback) {
        if (potionTypes.length < REQUIRED_CAPACITY) {
            potionTypes = Arrays.copyOf(potionTypes, REQUIRED_CAPACITY);
        }
    }
}
