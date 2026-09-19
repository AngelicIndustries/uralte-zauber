package org.fentanylsolutions.uraltezauber.mixins.late;

import net.coderbot.iris.pipeline.HandRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.client.render.SpectralItemEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizons.angelica.compat.mojang.InteractionHand;

/** Routes spectral items through Angelica's post-water translucent hand pass. */
@Mixin(value = HandRenderer.class, remap = false)
public abstract class MixinAngelicaHandRenderer {

    @Inject(method = "canRender", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$noCasterHandsInPossessedView(CallbackInfoReturnable<Boolean> callback) {
        if (org.fentanylsolutions.uraltezauber.common.spell.Possession.active(Minecraft.getMinecraft().thePlayer))
            callback.setReturnValue(false);
    }

    @Inject(method = "isHandTranslucent", at = @At("RETURN"), cancellable = true)
    private void uraltezauber$treatSpectralItemsAsTranslucent(InteractionHand hand,
        CallbackInfoReturnable<Boolean> callback) {
        if (Minecraft.getMinecraft().thePlayer == null) {
            return;
        }
        ItemStack held = hand.getItemInHand(Minecraft.getMinecraft().thePlayer);
        if (SpectralItemEffects.usesCustomRender(held)) {
            callback.setReturnValue(true);
        }
    }
}
