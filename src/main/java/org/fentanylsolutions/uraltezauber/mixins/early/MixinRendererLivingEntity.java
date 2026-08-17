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

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Applies official tiled material effects to living entity models. */
@Mixin(RendererLivingEntity.class)
public abstract class MixinRendererLivingEntity {

    private static final ResourceLocation URALTEZAUBER$OAK_TEXTURE = new ResourceLocation(
        "textures/blocks/log_oak.png");
    private static final ResourceLocation URALTEZAUBER$FROST_TEXTURE = new ResourceLocation(
        "uraltezauber",
        "textures/entity/frost_overlay.png");
    private static final ResourceLocation URALTEZAUBER$MIND_CONTROL_TEXTURE = new ResourceLocation(
        "uraltezauber",
        "textures/entity/mind_control_overlay.png");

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
    private void uraltezauber$finishMaterialEffects(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float ageInTicks, float netHeadYaw, float headPitch, float scale, CallbackInfo callback) {
        if (uraltezauber$hasOakflesh(entity)) {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glLoadIdentity();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, uraltezauber$previousTexture);
        }
    }

    @WrapOperation(
        method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RendererLivingEntity;renderModel("
                + "Lnet/minecraft/entity/EntityLivingBase;FFFFFF)V"))
    private void uraltezauber$renderMaterialEffects(RendererLivingEntity renderer, EntityLivingBase entity,
        float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale,
        Operation<Void> original) {
        original.call(renderer, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        if (uraltezauber$hasFrost(entity)) {
            uraltezauber$renderFrostOverlay(
                entity,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                scale);
        }
        if (uraltezauber$hasMindControl(entity)) {
            uraltezauber$renderMindControlOverlay(
                entity,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                scale);
        }
    }

    private static boolean uraltezauber$hasOakflesh(EntityLivingBase entity) {
        PotionEffect effect = ModPotions.oakflesh == null ? null : entity.getActivePotionEffect(ModPotions.oakflesh);
        return !entity.isInvisible() && effect != null && effect.getDuration() > 0;
    }

    private static boolean uraltezauber$hasFrost(EntityLivingBase entity) {
        PotionEffect effect = ModPotions.frost == null ? null : entity.getActivePotionEffect(ModPotions.frost);
        return !entity.isInvisible() && effect != null && effect.getDuration() > 0;
    }

    private static boolean uraltezauber$hasMindControl(EntityLivingBase entity) {
        PotionEffect effect = ModPotions.mindControl == null ? null
            : entity.getActivePotionEffect(ModPotions.mindControl);
        return !entity.isInvisible() && effect != null && effect.getDuration() > 0;
    }

    private void uraltezauber$renderFrostOverlay(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        try {
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(URALTEZAUBER$FROST_TEXTURE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
            GL11.glLoadIdentity();
            if (mainModel.boxList != null && !mainModel.boxList.isEmpty() && mainModel.boxList.get(0) != null) {
                ModelRenderer firstPart = mainModel.boxList.get(0);
                GL11.glScaled(firstPart.textureWidth / 16D, firstPart.textureHeight / 16D, 1);
            } else {
                GL11.glScaled(mainModel.textureWidth / 16D, mainModel.textureHeight / 16D, 1);
            }
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(true);
            GL11.glColor4f(1, 1, 1, 1);
            mainModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPopMatrix();
            GL11.glMatrixMode(previousMatrixMode);
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private void uraltezauber$renderMindControlOverlay(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        PotionEffect effect = entity.getActivePotionEffect(ModPotions.mindControl);
        if (effect == null) {
            return;
        }
        int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        try {
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(URALTEZAUBER$MIND_CONTROL_TEXTURE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
            GL11.glLoadIdentity();
            if (mainModel.boxList != null && !mainModel.boxList.isEmpty() && mainModel.boxList.get(0) != null) {
                ModelRenderer firstPart = mainModel.boxList.get(0);
                GL11.glScaled(firstPart.textureWidth / 16D, firstPart.textureHeight / 16D, 1);
            } else {
                GL11.glScaled(mainModel.textureWidth / 16D, mainModel.textureHeight / 16D, 1);
            }
            float partialTicks = Math.max(0, Math.min(1, ageInTicks - entity.ticksExisted));
            float offset = (entity.ticksExisted + partialTicks) * 0.003F;
            GL11.glTranslatef(offset, offset, 0);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDepthMask(true);
            float alpha = Math.max(0, Math.min(1, (effect.getDuration() - partialTicks) / 20F));
            GL11.glColor4f(1, 1, 1, alpha);
            mainModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPopMatrix();
            GL11.glMatrixMode(previousMatrixMode);
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }
}
