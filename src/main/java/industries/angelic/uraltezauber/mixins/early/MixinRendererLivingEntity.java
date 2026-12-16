package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.uraltezauber.client.render.DisintegrationVisual;
import industries.angelic.uraltezauber.client.render.LivingMaterialRenderContext;
import industries.angelic.uraltezauber.client.render.SkinTextureCache;
import industries.angelic.uraltezauber.client.render.StatueModelPose;
import industries.angelic.uraltezauber.client.render.StatuePoseCache;
import industries.angelic.uraltezauber.client.render.StatueSkins;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.statue.StatueMaterial;

/** Materializes the live base skin while leaving armor and every later renderer layer untouched. */
@Mixin(RendererLivingEntity.class)
public abstract class MixinRendererLivingEntity {

    private static final ResourceLocation URALTEZAUBER$MIND_CONTROL_TEXTURE = new ResourceLocation(
        "uraltezauber",
        "textures/entity/mind_control_overlay.png");

    @Shadow
    protected ModelBase mainModel;

    @WrapOperation(
        method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RendererLivingEntity;rotateCorpse(Lnet/minecraft/entity/EntityLivingBase;FFF)V"))
    private void uraltezauber$suspendedCaster(RendererLivingEntity renderer, EntityLivingBase entity, float age,
        float yaw, float partial, Operation<Void> original) {
        original.call(renderer, entity, age, yaw, partial);
        if (entity instanceof net.minecraft.entity.player.EntityPlayer player
            && industries.angelic.uraltezauber.common.spell.Possession.active(player))
            industries.angelic.uraltezauber.client.render.PossessionPose.suspend(player, partial);
    }

    @WrapMethod(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V")
    private void uraltezauber$keepDissolvingBodyUpright(EntityLivingBase entity, double x, double y, double z,
        float yaw, float partial, Operation<Void> original) {
        if (industries.angelic.uraltezauber.client.render.StatueShatterVisual.hidden(entity)) return;
        partial = StatuePoseCache.animationPartial(entity, partial);
        double[] glide = StatuePoseCache.glideOffset(entity);
        if (glide != null) {
            x += glide[0];
            z += glide[1];
        }
        var mirage = industries.angelic.uraltezauber.client.render.MirageDisplacement.of(entity, partial);
        if (mirage != null) {
            x += mirage.x();
            y += mirage.y();
            z += mirage.z();
        }
        var previousMirage = industries.angelic.uraltezauber.client.render.MirageModel
            .enter(entity, partial, mirage != null && DisintegrationVisual.texture(entity) == null);
        int death = entity.deathTime, hurt = entity.hurtTime;
        try {
            if (DisintegrationVisual.texture(entity) != null) entity.deathTime = entity.hurtTime = 0;
            original.call(entity, x, y, z, yaw, partial);
        } finally {
            entity.deathTime = death;
            entity.hurtTime = hurt;
            industries.angelic.uraltezauber.client.render.MirageModel.restore(previousMirage);
        }
    }

    @Inject(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V", at = @At("HEAD"))
    private void uraltezauber$captureVisiblePose(EntityLivingBase entity, double x, double y, double z, float entityYaw,
        float partialTicks, CallbackInfo callback) {
        StatuePoseCache.capture(
            entity,
            x + RenderManager.renderPosX,
            y + RenderManager.renderPosY,
            z + RenderManager.renderPosZ,
            entityYaw,
            partialTicks);
    }

    @WrapOperation(
        method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RendererLivingEntity;renderModel("
                + "Lnet/minecraft/entity/EntityLivingBase;FFFFFF)V"))
    private void uraltezauber$renderMaterializedSkin(RendererLivingEntity renderer, EntityLivingBase entity,
        float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale,
        Operation<Void> original) {
        ResourceLocation dissolve = DisintegrationVisual.texture(entity);
        if (dissolve != null) {
            float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
            try {
                GL11.glDisable(GL11.GL_LIGHTING);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
                uraltezauber$renderReplacement(
                    renderer,
                    entity,
                    limbSwing,
                    limbSwingAmount,
                    ageInTicks,
                    netHeadYaw,
                    headPitch,
                    scale,
                    original,
                    dissolve,
                    1,
                    1,
                    1,
                    1);
            } finally {
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
                GL11.glPopAttrib();
            }
            return;
        }
        // A minion a sneaking click would let go pulses grey; a model takes the GL colour
        if (industries.angelic.uraltezauber.client.render.GreyPulse.amount() > 0)
            industries.angelic.uraltezauber.client.render.GreyPulse.color(1, 1, 1, 1);
        StatueMaterial statueMaterial = StatueSkins.material(entity);
        ResourceLocation statuePattern = StatueSkins.pattern(statueMaterial);
        if (statuePattern != null) {
            // The render manager already draws a statue's whole render call in its material; this covers renderers
            // drawn some other way
            StatueModelPose.restore(entity, mainModel);
            try {
                uraltezauber$renderMaterial(
                    renderer,
                    entity,
                    limbSwing,
                    limbSwingAmount,
                    ageInTicks,
                    netHeadYaw,
                    headPitch,
                    scale,
                    original,
                    statuePattern,
                    StatueSkins.tint(statueMaterial),
                    false);
            } finally {
                StatueModelPose.capture(entity, mainModel);
            }
            return;
        }

        boolean frost = uraltezauber$hasFrost(entity);
        boolean ironflesh = !entity.isInvisible() && ModPotions.ironflesh != null
            && entity.isPotionActive(ModPotions.ironflesh);
        boolean diamondflesh = !entity.isInvisible() && ModPotions.diamondflesh != null
            && entity.isPotionActive(ModPotions.diamondflesh);
        if (diamondflesh || ironflesh || uraltezauber$hasOakflesh(entity)) {
            uraltezauber$renderMaterial(
                renderer,
                entity,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                scale,
                original,
                diamondflesh ? StatueSkins.DIAMOND : ironflesh ? StatueSkins.IRON : StatueSkins.OAK,
                SkinTextureCache.OPAQUE_WHITE,
                frost);
        } else if (frost) {
            uraltezauber$renderFrostedBase(
                renderer,
                entity,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                scale,
                original);
        } else {
            original.call(renderer, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }
        if (uraltezauber$hasMindControl(entity)) {
            PotionEffect effect = entity.getActivePotionEffect(ModPotions.mindControl);
            float partialTicks = Math.max(0, Math.min(1, ageInTicks - entity.ticksExisted));
            float alpha = Math.max(0, Math.min(1, (effect.getDuration() - partialTicks) / 20F));
            float offset = (entity.ticksExisted + partialTicks) * 0.003F;
            uraltezauber$renderOverlay(
                renderer,
                entity,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                scale,
                original,
                URALTEZAUBER$MIND_CONTROL_TEXTURE,
                alpha,
                GL11.GL_SRC_ALPHA,
                GL11.GL_ONE,
                offset);
        }
    }

    @Unique
    private static boolean uraltezauber$hasOakflesh(EntityLivingBase entity) {
        PotionEffect effect = ModPotions.oakflesh == null ? null : entity.getActivePotionEffect(ModPotions.oakflesh);
        return !entity.isInvisible() && effect != null && effect.getDuration() > 0;
    }

    @Unique
    private static boolean uraltezauber$hasFrost(EntityLivingBase entity) {
        PotionEffect effect = ModPotions.frost == null ? null : entity.getActivePotionEffect(ModPotions.frost);
        return !entity.isInvisible() && effect != null && effect.getDuration() > 0;
    }

    @Unique
    private static boolean uraltezauber$hasMindControl(EntityLivingBase entity) {
        PotionEffect effect = ModPotions.mindControl == null ? null
            : entity.getActivePotionEffect(ModPotions.mindControl);
        return !entity.isInvisible() && effect != null && effect.getDuration() > 0;
    }

    /** Draws the model with every skin it binds turned to {@code pattern}, keeping each skin's own alpha. */
    @Unique
    private void uraltezauber$renderMaterial(RendererLivingEntity renderer, EntityLivingBase entity, float limbSwing,
        float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale,
        Operation<Void> original, ResourceLocation pattern, int tint, boolean frost) {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        boolean restoreInvisible = entity.isInvisible();
        LivingMaterialRenderContext.pushMaterial(pattern, frost, StatueSkins.textureWidth(mainModel), tint);
        try {
            // The tint and its alpha are baked into the skin. An opaque material leaves blending to the renderer,
            // so a translucent wing stays translucent
            if (tint >>> 24 < 255) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            GL11.glDepthMask(true);
            GL11.glColor4f(1, 1, 1, 1);
            if (restoreInvisible) entity.setInvisible(false);
            original.call(renderer, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            if (restoreInvisible) entity.setInvisible(true);
            LivingMaterialRenderContext.pop();
            GL11.glPopAttrib();
        }
    }

    @Unique
    private void uraltezauber$renderReplacement(RendererLivingEntity renderer, EntityLivingBase entity, float limbSwing,
        float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale,
        Operation<Void> original, ResourceLocation texture, float red, float green, float blue, float alpha) {
        int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        try {
            uraltezauber$prepareTexture(texture);
            uraltezauber$applyTiledTexture(0);
            if (texture.getResourcePath()
                .startsWith("textures/entity/disintegrate_overlay/")) GL11.glScaled(.5, .5, 1);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            if (alpha < 1) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            } else {
                GL11.glDisable(GL11.GL_BLEND);
            }
            GL11.glDepthMask(true);
            GL11.glColor4f(red, green, blue, alpha);
            uraltezauber$callWithTexture(
                renderer,
                entity,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                scale,
                original,
                texture,
                true);
        } finally {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPopMatrix();
            GL11.glMatrixMode(previousMatrixMode);
            GL11.glPopAttrib();
        }
    }

    @Unique
    private static void uraltezauber$renderFrostedBase(RendererLivingEntity renderer, EntityLivingBase entity,
        float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale,
        Operation<Void> original) {
        LivingMaterialRenderContext.pushFrost();
        try {
            original.call(renderer, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            LivingMaterialRenderContext.pop();
        }
    }

    @Unique
    private void uraltezauber$renderOverlay(RendererLivingEntity renderer, EntityLivingBase entity, float limbSwing,
        float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale,
        Operation<Void> original, ResourceLocation texture, float alpha, int sourceBlend, int destinationBlend,
        float textureOffset) {
        int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        try {
            uraltezauber$prepareTexture(texture);
            uraltezauber$applyTiledTexture(textureOffset);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(sourceBlend, destinationBlend);
            GL11.glDepthMask(false);
            GL11.glDepthFunc(GL11.GL_EQUAL);
            GL11.glColor4f(1, 1, 1, alpha);
            uraltezauber$callWithTexture(
                renderer,
                entity,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                scale,
                original,
                texture,
                false);
        } finally {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPopMatrix();
            GL11.glMatrixMode(previousMatrixMode);
            GL11.glPopAttrib();
        }
    }

    @Unique
    private void uraltezauber$applyTiledTexture(float offset) {
        GL11.glLoadIdentity();
        if (mainModel.boxList != null && !mainModel.boxList.isEmpty() && mainModel.boxList.get(0) != null) {
            ModelRenderer firstPart = mainModel.boxList.get(0);
            GL11.glScaled(firstPart.textureWidth / 16D, firstPart.textureHeight / 16D, 1);
        } else {
            GL11.glScaled(mainModel.textureWidth / 16D, mainModel.textureHeight / 16D, 1);
        }
        if (offset != 0) {
            GL11.glTranslatef(offset, offset, 0);
        }
    }

    @Unique
    private static void uraltezauber$prepareTexture(ResourceLocation texture) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
    }

    @Unique
    private static void uraltezauber$callWithTexture(RendererLivingEntity renderer, EntityLivingBase entity,
        float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale,
        Operation<Void> original, ResourceLocation texture, boolean forceVisible) {
        boolean restoreInvisible = forceVisible && entity.isInvisible();
        LivingMaterialRenderContext.push(texture);
        try {
            if (restoreInvisible) {
                entity.setInvisible(false);
            }
            original.call(renderer, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            if (restoreInvisible) {
                entity.setInvisible(true);
            }
            LivingMaterialRenderContext.pop();
        }
    }
}
