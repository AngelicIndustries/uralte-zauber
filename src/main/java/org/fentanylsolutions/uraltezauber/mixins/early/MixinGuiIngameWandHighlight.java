package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla names the held item again whenever its data changes. A wand's data changes in hand all the time, its mana
 * and the dial it keeps for each spell; while it stays in the same slot, it is the same wand, so its name keeps fading.
 */
@Mixin(GuiIngame.class)
public abstract class MixinGuiIngameWandHighlight {

    @Shadow
    private ItemStack highlightingItemStack;

    @Unique
    private int uraltezauber$highlightedSlot = -1;

    @Inject(method = "updateTick", at = @At("HEAD"))
    private void uraltezauber$keepWandHighlight(CallbackInfo callback) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        int slot = mc.thePlayer.inventory.currentItem;
        ItemStack held = mc.thePlayer.inventory.getCurrentItem();
        if (slot == uraltezauber$highlightedSlot && held != null
            && highlightingItemStack != null
            && held.getItem() instanceof WandItem
            && held.getItem() == highlightingItemStack.getItem()) highlightingItemStack = held;
        uraltezauber$highlightedSlot = slot;
    }
}
