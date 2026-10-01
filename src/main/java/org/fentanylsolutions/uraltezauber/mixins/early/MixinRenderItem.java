package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.api.mana.ManaStorageItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.llamalad7.mixinextras.sugar.Local;

@Mixin(RenderItem.class)
public abstract class MixinRenderItem {

    @ModifyArg(
        method = "renderItemOverlayIntoGUI(Lnet/minecraft/client/gui/FontRenderer;"
            + "Lnet/minecraft/client/renderer/texture/TextureManager;Lnet/minecraft/item/ItemStack;"
            + "IILjava/lang/String;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RenderItem;"
                + "renderQuad(Lnet/minecraft/client/renderer/Tessellator;IIIII)V",
            ordinal = 2),
        index = 5)
    private int uraltezauber$useWandManaBarColor(int vanillaColor, @Local(argsOnly = true) ItemStack stack) {
        if (stack.getItem() instanceof ManaStorageItem storage) {
            return storage.getManaBarColor(stack);
        }
        return ConjuredItemData.isConjuredItem(stack) ? ConjuredItemData.getTimerBarColor(
            stack.getItem()
                .getDurabilityForDisplay(stack))
            : vanillaColor;
    }
}
