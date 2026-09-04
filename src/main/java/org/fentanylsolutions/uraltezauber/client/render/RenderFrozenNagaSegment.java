package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;
import org.fentanylsolutions.uraltezauber.common.statue.MultipartEntitySupport;
import org.fentanylsolutions.uraltezauber.common.statue.StatueMaterial;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import twilightforest.TwilightForestMod;
import twilightforest.client.model.ModelTFNaga;
import twilightforest.entity.boss.EntityTFNagaSegment;

/** Extends Twilight Forest's non-living Naga-segment renderer to every live statue material. */
@SideOnly(Side.CLIENT)
public final class RenderFrozenNagaSegment extends Render {

    private static final ResourceLocation NORMAL_TEXTURE = new ResourceLocation(
        TwilightForestMod.MODEL_DIR + "nagasegment.png");
    private static final ResourceLocation ICE_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/ice_statue_skin.png");
    private static final ResourceLocation STONE_TEXTURE = new ResourceLocation("textures/blocks/stone.png");
    private final ModelBase model = new ModelTFNaga();

    public static void register() {
        RenderingRegistry.registerEntityRenderingHandler(EntityTFNagaSegment.class, new RenderFrozenNagaSegment());
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        try {
            GL11.glTranslatef((float) x, (float) y, (float) z);
            GL11.glRotatef(180 - MathHelper.wrapAngleTo180_float(yaw), 0, 1, 0);
            float pitch = entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks;
            GL11.glRotatef(pitch, 1, 0, 0);
            GL11.glScalef(-1, -1, 1);

            EntityLivingBase owner = MultipartEntitySupport.resolveLivingOwner(entity);
            StatueMaterial material = FrozenEntityState.material(owner);
            if (material != StatueMaterial.NONE) {
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                GL11.glAlphaFunc(GL11.GL_GREATER, 0.01F);
                if (material == StatueMaterial.ICE) {
                    GL11.glEnable(GL11.GL_BLEND);
                    GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                } else {
                    GL11.glDisable(GL11.GL_BLEND);
                }
                GL11.glDepthMask(true);
                GL11.glEnable(GL11.GL_CULL_FACE);
                bindMaterialTexture(material);
            } else {
                bindTexture(NORMAL_TEXTURE);
                GL11.glColor4f(1, 1, 1, 1);
            }
            model.render(entity, 0, 0, -0.1F, 0, 0, 0.0625F);
        } finally {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glMatrixMode(previousMatrixMode);
            GL11.glPopAttrib();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return NORMAL_TEXTURE;
    }

    private void bindMaterialTexture(StatueMaterial material) {
        bindTexture(material == StatueMaterial.ICE ? ICE_TEXTURE : STONE_TEXTURE);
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
        if (material == StatueMaterial.ICE) {
            GL11.glColor4f(0.72F, 0.88F, 1, 0.76F);
        } else {
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

}
