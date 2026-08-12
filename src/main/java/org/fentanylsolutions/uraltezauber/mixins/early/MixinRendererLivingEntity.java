package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces an Oakflesh target's base skin with the official tiled vanilla oak-log surface. */
@Mixin(RendererLivingEntity.class)
public abstract class MixinRendererLivingEntity {

    private static final ResourceLocation URALTEZAUBER$OAK_TEXTURE = new ResourceLocation(
        "textures/blocks/log_oak.png");

    @Shadow
    protected ModelBase mainModel;

    @Unique
    private int uraltezauber$previousTexture;

    @Inject(
        method = "renderModel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/ModelBase;render(Lnet/minecraft/entity/Entity;FFFFFF)V",
            ordinal = 0,
            shift = At.Shift.BEFORE))
    private void uraltezauber$beginOakflesh(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float ageInTicks, float netHeadYaw, float headPitch, float scale, CallbackInfo callback) {
        if (!uraltezauber$hasOakflesh(entity)) {
            return;
        }

        uraltezauber$previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(URALTEZAUBER$OAK_TEXTURE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        if (mainModel.boxList != null && !mainModel.boxList.isEmpty() && mainModel.boxList.get(0) != null) {
            ModelRenderer firstPart = mainModel.boxList.get(0);
            GL11.glScaled(firstPart.textureWidth / 16D, firstPart.textureHeight / 16D, 1);
        } else {
            GL11.glScaled(mainModel.textureWidth / 16D, mainModel.textureHeight / 16D, 1);
        }
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    @Inject(
        method = "renderModel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/ModelBase;render(Lnet/minecraft/entity/Entity;FFFFFF)V",
            ordinal = 0,
            shift = At.Shift.AFTER))
    private void uraltezauber$endOakflesh(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float ageInTicks, float netHeadYaw, float headPitch, float scale, CallbackInfo callback) {
        if (!uraltezauber$hasOakflesh(entity)) {
            return;
        }

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, uraltezauber$previousTexture);
    }

    private static boolean uraltezauber$hasOakflesh(EntityLivingBase entity) {
        PotionEffect effect = ModPotions.oakflesh == null ? null : entity.getActivePotionEffect(ModPotions.oakflesh);
        return !entity.isInvisible() && effect != null && effect.getDuration() > 0;
    }
}
