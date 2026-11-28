package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.uraltezauber.common.item.ConjuredItemSlots;

/** Rejects conjured items from every non-player GUI inventory. */
@Mixin(Slot.class)
public abstract class MixinSlot {

    @Shadow
    @Final
    public IInventory inventory;

    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$rejectConjuredItem(ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
        if (!ConjuredItemSlots.canInsert(stack, inventory)) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "putStack", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$preventConjuredItemInsertion(ItemStack stack, CallbackInfo callback) {
        if (!ConjuredItemSlots.canInsert(stack, inventory)) {
            callback.cancel();
        }
    }
}
