package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.renderer.Tessellator;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import industries.angelic.uraltezauber.client.render.GreyPulse;

/** Turns the tessellator's colours toward their grey while a spell a sneaking click would let go is drawn. */
@Mixin(Tessellator.class)
public abstract class MixinTessellatorGreyPulse {

    @WrapMethod(method = "setColorRGBA(IIII)V")
    private void uraltezauber$greyPulse(int red, int green, int blue, int alpha, Operation<Void> original) {
        float amount = GreyPulse.amount();
        if (amount <= 0) {
            original.call(red, green, blue, alpha);
            return;
        }
        int grey = GreyPulse.grey(red, green, blue);
        original.call(
            GreyPulse.shade(red, grey, amount),
            GreyPulse.shade(green, grey, amount),
            GreyPulse.shade(blue, grey, amount),
            GreyPulse.fade(alpha, amount));
    }
}
