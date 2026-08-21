package org.fentanylsolutions.uraltezauber.client.render;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderZombie;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws the real frozen entity, armor, and held equipment as carved ice. */
@SideOnly(Side.CLIENT)
public final class FrozenEntityRenderer {

    private static final ResourceLocation ICE_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/ice_statue_skin.png");
    private static final ResourceLocation STONE_TEXTURE = new ResourceLocation("textures/blocks/stone.png");
    private static final float MODEL_SCALE = 0.0625F;
    private static final float ICE_ALPHA = 0.76F;
    private static final Set<Class<?>> WARNED_RENDERERS = new HashSet<>();

    private static final Method SELECT_ZOMBIE_MODEL = ReflectionHelper
        .findMethod(RenderZombie.class, null, new String[] { "func_82427_a" }, EntityZombie.class);
    private static final Method PRE_RENDER = ReflectionHelper.findMethod(
        RendererLivingEntity.class,
        null,
        new String[] { "func_77041_b", "preRenderCallback" },
        EntityLivingBase.class,
        float.class);
    private static final Method RENDER_LIVING_AT = ReflectionHelper.findMethod(
        RendererLivingEntity.class,
        null,
        new String[] { "func_77039_a", "renderLivingAt" },
        EntityLivingBase.class,
        double.class,
        double.class,
        double.class);
    private static final Method ROTATE_CORPSE = ReflectionHelper.findMethod(
        RendererLivingEntity.class,
        null,
        new String[] { "func_77043_a", "rotateCorpse" },
        EntityLivingBase.class,
        float.class,
        float.class,
        float.class);
    private static final Method HANDLE_ROTATION_FLOAT = ReflectionHelper.findMethod(
        RendererLivingEntity.class,
        null,
        new String[] { "func_77044_a", "handleRotationFloat" },
        EntityLivingBase.class,
        float.class);
    private static final Method SHOULD_RENDER_PASS = ReflectionHelper.findMethod(
        RendererLivingEntity.class,
        null,
        new String[] { "func_77032_a", "shouldRenderPass" },
        EntityLivingBase.class,
        int.class,
        float.class);
    private static final Method RENDER_EQUIPPED_ITEMS = ReflectionHelper.findMethod(
        RendererLivingEntity.class,
        null,
        new String[] { "func_77029_c", "renderEquippedItems" },
        EntityLivingBase.class,
        float.class);
    private static final Method PASS_SPECIAL_RENDER = ReflectionHelper.findMethod(
        RendererLivingEntity.class,
        null,
        new String[] { "func_77033_b", "passSpecialRender" },
        EntityLivingBase.class,
        double.class,
        double.class,
        double.class);
    private static final Field MAIN_MODEL = ReflectionHelper
        .findField(RendererLivingEntity.class, "field_77045_g", "mainModel");
    private static final Field RENDER_PASS_MODEL = ReflectionHelper
        .findField(RendererLivingEntity.class, "field_77046_h", "renderPassModel");

    public static boolean render(EntityLivingBase entity, RendererLivingEntity renderer, double x, double y, double z,
        float partialTicks) {
        return render(entity, renderer, x, y, z, partialTicks, true);
    }

    /** Draws a captured entity as opaque, tiled vanilla stone for Petrify. */
    public static boolean renderStone(EntityLivingBase entity, RendererLivingEntity renderer, double x, double y,
        double z, float partialTicks) {
        return render(entity, renderer, x, y, z, partialTicks, false);
    }

    private static boolean render(EntityLivingBase entity, RendererLivingEntity renderer, double x, double y, double z,
        float partialTicks, boolean ice) {
        GL11.glPushMatrix();
        try {
            RENDER_LIVING_AT.invoke(renderer, entity, x, y, z);
            float rotationFloat = (Float) HANDLE_ROTATION_FLOAT.invoke(renderer, entity, partialTicks);
            ROTATE_CORPSE.invoke(renderer, entity, rotationFloat, entity.renderYawOffset, partialTicks);
            applyEntityLight(entity, partialTicks);

            if (renderer instanceof RenderZombie zombieRenderer && entity instanceof EntityZombie zombie) {
                SELECT_ZOMBIE_MODEL.invoke(zombieRenderer, zombie);
            }

            ModelBase mainModel = (ModelBase) MAIN_MODEL.get(renderer);
            prepareModel(mainModel, entity, partialTicks);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.01F);
            if (ice) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            } else {
                GL11.glDisable(GL11.GL_BLEND);
            }
            GL11.glDepthMask(true);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glScalef(-1, -1, 1);
            PRE_RENDER.invoke(renderer, entity, partialTicks);
            GL11.glTranslatef(0, -1.5F, 0);

            bindTiledTexture(
                mainModel,
                ice ? ICE_TEXTURE : STONE_TEXTURE,
                ice ? 0.72F : 1,
                ice ? 0.88F : 1,
                1,
                ice ? ICE_ALPHA : 1);
            renderFrozenModel(mainModel, entity, rotationFloat);
            if (ice) {
                renderFrozenPasses(renderer, entity, rotationFloat, partialTicks);
                renderFrostedEquipment(renderer, entity, partialTicks);
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            warnOnce(renderer.getClass(), exception);
            return false;
        } finally {
            resetTextureMatrix();
            GL11.glDepthMask(true);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glPopMatrix();
        }
        if (ice) {
            try {
                PASS_SPECIAL_RENDER.invoke(renderer, entity, x, y, z);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                warnOnce(renderer.getClass(), exception);
            }
        }
        return true;
    }

    private static void renderFrozenPasses(RendererLivingEntity renderer, EntityLivingBase entity, float rotationFloat,
        float partialTicks) throws ReflectiveOperationException {
        for (int pass = 0; pass < 4; pass++) {
            int result = (Integer) SHOULD_RENDER_PASS.invoke(renderer, entity, pass, partialTicks);
            if (result <= 0) {
                continue;
            }
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(true);
            GL11.glColor4f(0.72F, 0.88F, 1, ICE_ALPHA);
            ModelBase passModel = (ModelBase) RENDER_PASS_MODEL.get(renderer);
            if (passModel != null) {
                prepareModel(passModel, entity, partialTicks);
                bindIceTexture(passModel);
                renderFrozenModel(passModel, entity, rotationFloat);
            }
        }
    }

    private static void renderFrostedEquipment(RendererLivingEntity renderer, EntityLivingBase entity,
        float partialTicks) throws ReflectiveOperationException {
        resetTextureMatrix();
        GL11.glColor4f(0.68F, 0.84F, 1, 0.72F);
        RENDER_EQUIPPED_ITEMS.invoke(renderer, entity, partialTicks);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void prepareModel(ModelBase model, EntityLivingBase entity, float partialTicks) {
        model.isRiding = entity.isRiding();
        model.isChild = entity.isChild();
        model.onGround = 0;
        model.setLivingAnimations(entity, 0, 0, partialTicks);
    }

    private static void renderFrozenModel(ModelBase model, EntityLivingBase entity, float rotationFloat) {
        float headYaw = entity.rotationYawHead - entity.renderYawOffset;
        model.render(entity, 0, 0, rotationFloat, headYaw, entity.rotationPitch, MODEL_SCALE);
    }

    static void bindIceTexture(ModelBase model) {
        bindTiledTexture(model, ICE_TEXTURE, 0.72F, 0.88F, 1, ICE_ALPHA);
    }

    private static void bindTiledTexture(ModelBase model, ResourceLocation texture, float red, float green, float blue,
        float alpha) {
        Minecraft.getMinecraft().renderEngine.bindTexture(texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        float width = model.textureWidth;
        float height = model.textureHeight;
        if (model.boxList != null && !model.boxList.isEmpty() && model.boxList.get(0) != null) {
            ModelRenderer box = model.boxList.get(0);
            width = box.textureWidth;
            height = box.textureHeight;
        }
        GL11.glScalef(width / 16, height / 16, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glColor4f(red, green, blue, alpha);
    }

    static void resetTextureMatrix() {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    private static void applyEntityLight(EntityLivingBase entity, float partialTicks) {
        int brightness = entity.getBrightnessForRender(partialTicks);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, brightness % 65_536, brightness / 65_536);
    }

    private static void warnOnce(Class<?> rendererType, Exception exception) {
        if (WARNED_RENDERERS.add(rendererType)) {
            UralteZauber.LOG.warn("Unable to apply the statue model pass to {}", rendererType.getName(), exception);
        }
    }

    private FrozenEntityRenderer() {}
}
