package industries.angelic.uraltezauber.mixins.late;

import net.coderbot.iris.pipeline.HandRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizons.angelica.compat.mojang.InteractionHand;

import industries.angelic.uraltezauber.client.render.SpectralItemEffects;

/** Routes spectral items through Angelica's post-water translucent hand pass. */
@Mixin(value = HandRenderer.class, remap = false)
public abstract class MixinAngelicaHandRenderer {

    @Inject(method = "canRender", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$noCasterHandsInPossessedView(CallbackInfoReturnable<Boolean> callback) {
        if (industries.angelic.uraltezauber.common.spell.Possession.active(Minecraft.getMinecraft().thePlayer)
            && !industries.angelic.uraltezauber.client.render.PossessionHands.supported())
            callback.setReturnValue(false);
    }

    /**
     * Angelica's item renderer picks each item's hand pass with this, and {@code isHandTranslucent} asks it too, so a
     * spectral item is drawn after water rather than under it.
     */
    @Inject(method = "isItemTranslucent", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$treatSpectralItemsAsTranslucent(ItemStack stack,
        CallbackInfoReturnable<Boolean> callback) {
        if (SpectralItemEffects.usesCustomRender(stack)) {
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "isHandTranslucent", at = @At("RETURN"), cancellable = true)
    private void uraltezauber$solidHandsInPossessedView(InteractionHand hand,
        CallbackInfoReturnable<Boolean> callback) {
        if (Minecraft.getMinecraft().thePlayer != null
            && industries.angelic.uraltezauber.common.spell.Possession.active(Minecraft.getMinecraft().thePlayer)) {
            // The replacement item uses the solid pass, regardless of the distant caster's held item.
            callback.setReturnValue(false);
        }
    }
}
