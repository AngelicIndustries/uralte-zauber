package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import industries.angelic.uraltezauber.api.item.ConjuredItemData;
import industries.angelic.uraltezauber.api.mana.ManaStorageItem;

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

    /** A conjured item kept while its caster pays has no time running out, so it shows no bar. */
    @WrapOperation(
        method = "renderItemOverlayIntoGUI(Lnet/minecraft/client/gui/FontRenderer;"
            + "Lnet/minecraft/client/renderer/texture/TextureManager;Lnet/minecraft/item/ItemStack;"
            + "IILjava/lang/String;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/item/Item;showDurabilityBar(Lnet/minecraft/item/ItemStack;)Z",
            remap = false))
    private boolean uraltezauber$hideSustainedTimer(Item item, ItemStack stack, Operation<Boolean> original) {
        if (ConjuredItemData.isConjuredItem(stack) && !ConjuredItemData.showsTimer(stack)) return false;
        return original.call(item, stack);
    }
}
