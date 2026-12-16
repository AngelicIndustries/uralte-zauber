package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.client.input.LecternBinding;

/** Backhand replaces the click method. Intercept the press before either implementation swings the arm. */
@Mixin(value = Minecraft.class, priority = 900)
public abstract class MixinLecternUse {

    @Inject(method = "func_147121_ag", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$useLectern(CallbackInfo callback) {
        if (LecternBinding.use(Minecraft.getMinecraft())) callback.cancel();
    }
}
