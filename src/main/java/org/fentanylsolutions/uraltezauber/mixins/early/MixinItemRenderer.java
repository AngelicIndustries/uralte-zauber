package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.client.audio.WandChargeEffects;
import org.fentanylsolutions.uraltezauber.client.render.SpectralItemEffects;
import org.fentanylsolutions.uraltezauber.client.render.WandCastingAnimations;
import org.fentanylsolutions.uraltezauber.client.render.WandCastingDiagnostics;
import org.fentanylsolutions.uraltezauber.client.render.WandHelixPreview;
import org.fentanylsolutions.uraltezauber.client.render.WandReadyEffects;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;

/** Shared first-person item rendering fixes and wand presentation hooks. */
@Mixin(ItemRenderer.class)
public abstract class MixinItemRenderer {

    @Shadow
    private ItemStack itemToRender;

    @Shadow
    private float equippedProgress;

    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$hideHeldItemForHelixPreview(float partialTicks, CallbackInfo callback) {
        // Shader hand passes can bypass Forge's RenderHandEvent, but still call this renderer.
        if (org.fentanylsolutions.uraltezauber.common.spell.Possession
            .active(net.minecraft.client.Minecraft.getMinecraft().thePlayer)) {
            org.fentanylsolutions.uraltezauber.client.render.PossessionHands
                .render((ItemRenderer) (Object) this, partialTicks);
            callback.cancel();
            return;
        }
        if (WandChargeEffects.INSTANCE.consumeLaunchBob(itemToRender)) {
            equippedProgress = 0;
        }
        WandCastingDiagnostics.captureFirstPersonHandFrame(partialTicks, itemToRender);
        if (WandHelixPreview.isEnabled()) {
            callback.cancel();
        }
    }

    @Inject(method = { "resetEquippedProgress", "resetEquippedProgress2" }, at = @At("HEAD"), cancellable = true)
    private void uraltezauber$delayChargedWandEquipReset(CallbackInfo callback) {
        if (WandChargeEffects.INSTANCE.shouldSuppressEquipReset(itemToRender)) {
            callback.cancel();
        }
    }

    // renderItem is Forge's own overload and keeps its name, but renderItemIn2D is vanilla's and must be remapped
    @Inject(
        method = "renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;I"
            + "Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItemIn2D("
                + "Lnet/minecraft/client/renderer/Tessellator;FFFFIIF)V",
            ordinal = 0,
            shift = At.Shift.BEFORE,
            remap = true),
        remap = false)
    private void uraltezauber$applyCastingIconTransform(EntityLivingBase holder, ItemStack stack, int pass,
        ItemRenderType type, CallbackInfo callback) {
        if (holder instanceof EntityPlayer player) {
            WandCastingAnimations.transformRenderedIcon(player, stack, type);
        }
    }

    @Inject(
        method = "renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;I"
            + "Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItemIn2D("
                + "Lnet/minecraft/client/renderer/Tessellator;FFFFIIF)V",
            ordinal = 0,
            shift = At.Shift.AFTER,
            remap = true),
        remap = false)
    private void uraltezauber$renderReadyWandEffect(EntityLivingBase holder, ItemStack stack, int pass,
        ItemRenderType type, CallbackInfo callback) {
        if (holder instanceof EntityPlayer player) {
            SpectralItemEffects.renderAfterItem(player, stack, pass, type);
            WandReadyEffects.renderAfterWand(player, stack, pass, type);
        }
    }

    @Inject(
        method = "renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;I"
            + "Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;)V",
        at = @At("HEAD"),
        remap = false)
    private void uraltezauber$enableConjuredTransparency(EntityLivingBase holder, ItemStack stack, int pass,
        ItemRenderType type, CallbackInfo callback, @Share("blendWasEnabled") LocalBooleanRef blendWasEnabled,
        @Share("depthWriteWasEnabled") LocalBooleanRef depthWriteWasEnabled,
        @Share("colorWriteWasEnabled") LocalBooleanRef colorWriteWasEnabled,
        @Share("customSpectralRender") LocalBooleanRef customSpectralRender) {
        if (!ConjuredItemData.isConjuredItem(stack)) {
            return;
        }
        blendWasEnabled.set(GL11.glIsEnabled(GL11.GL_BLEND));
        depthWriteWasEnabled.set(GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK));
        colorWriteWasEnabled.set(GL11.glGetBoolean(GL11.GL_COLOR_WRITEMASK));
        customSpectralRender.set(SpectralItemEffects.usesCustomRender(stack));
        SpectralItemEffects.beginCustomRender(stack);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDepthMask(false);
        if (customSpectralRender.get()) {
            GL11.glColorMask(false, false, false, false);
        }
        // Preserve the destination alpha used by deferred shader water while blending the spectral RGB normally.
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
    }

    @Inject(
        method = "renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;I"
            + "Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;)V",
        at = @At("RETURN"),
        remap = false)
    private void uraltezauber$restoreConjuredTransparency(EntityLivingBase holder, ItemStack stack, int pass,
        ItemRenderType type, CallbackInfo callback, @Share("blendWasEnabled") LocalBooleanRef blendWasEnabled,
        @Share("depthWriteWasEnabled") LocalBooleanRef depthWriteWasEnabled,
        @Share("colorWriteWasEnabled") LocalBooleanRef colorWriteWasEnabled,
        @Share("customSpectralRender") LocalBooleanRef customSpectralRender) {
        if (!ConjuredItemData.isConjuredItem(stack)) {
            return;
        }
        GL11.glDepthMask(depthWriteWasEnabled.get());
        if (customSpectralRender.get()) {
            boolean colorWrite = colorWriteWasEnabled.get();
            GL11.glColorMask(colorWrite, colorWrite, colorWrite, colorWrite);
        }
        SpectralItemEffects.endCustomRender(stack);
        if (blendWasEnabled.get()) {
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        } else {
            GL11.glDisable(GL11.GL_BLEND);
        }
    }

    @Redirect(
        method = "updateEquippedItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;getItemDamage()I", ordinal = 0))
    private int uraltezauber$ignoreConjuredTimerDamage(ItemStack current) {
        if (ConjuredItemData.isConjuredItem(current) && itemToRender != null
            && current.getItem() == itemToRender.getItem()) {
            return itemToRender.getItemDamage();
        }
        return current.getItemDamage();
    }
}
