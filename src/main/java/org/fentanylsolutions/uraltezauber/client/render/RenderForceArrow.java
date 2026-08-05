package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntityForceArrow;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Faithful 1.12 Force Arrow body with five animated, expanding force rings. */
@SideOnly(Side.CLIENT)
public final class RenderForceArrow extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "uraltezauber",
        "textures/entity/force_arrow.png");
    private static final float MODEL_SCALE = 0.05625F * 0.8F;
    private static final double PIXEL = 1D / 32;

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityForceArrow arrow = (EntityForceArrow) entity;
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean rescaleNormal = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
        int sourceBlend = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int destinationBlend = GL11.glGetInteger(GL11.GL_BLEND_DST);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        bindEntityTexture(arrow);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glTranslatef((float) x, (float) y, (float) z);
            GL11.glRotatef(
                arrow.prevRotationYaw + (arrow.rotationYaw - arrow.prevRotationYaw) * partialTicks - 90,
                0,
                1,
                0);
            GL11.glRotatef(
                arrow.prevRotationPitch + (arrow.rotationPitch - arrow.prevRotationPitch) * partialTicks,
                0,
                0,
                1);
            GL11.glRotatef(180, 0, 1, 0);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glRotatef(45, 1, 0, 0);
            GL11.glScalef(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
            GL11.glTranslatef(-4, 0, 0);
            GL11.glColor4f(1, 1, 1, 1);
            drawModel(arrow);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glBlendFunc(sourceBlend, destinationBlend);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL11.GL_BLEND, blending);
            setEnabled(GL12.GL_RESCALE_NORMAL, rescaleNormal);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    private static void drawModel(EntityForceArrow arrow) {
        Tessellator tessellator = Tessellator.instance;

        drawQuad(tessellator, -5, 3.5, -3.5, -5, 3.5, 3.5, -5, -3.5, 3.5, -5, -3.5, -3.5, 0, 25 * PIXEL, 7 * PIXEL, 1);
        drawQuad(tessellator, -5, -3.5, -3.5, -5, -3.5, 3.5, -5, 3.5, 3.5, -5, 3.5, -3.5, 0, 25 * PIXEL, 7 * PIXEL, 1);

        for (int index = 0; index < 5; index++) {
            GL11.glColor4f(1, 1, 1, 1 - index * 0.2F);
            double age = index + (arrow.ticksExisted % 3) / 3D;
            double width = 2 + (Math.sqrt(age * 2) - 0.6) * 2;
            double ringX = -10 + age * 4;
            GL11.glNormal3f(MODEL_SCALE, 0, 0);
            drawQuad(
                tessellator,
                ringX,
                -width,
                -width,
                ringX,
                -width,
                width,
                ringX,
                width,
                width,
                ringX,
                width,
                -width,
                16 * PIXEL,
                0,
                1,
                16 * PIXEL);
            GL11.glNormal3f(-MODEL_SCALE, 0, 0);
            drawQuad(
                tessellator,
                ringX,
                width,
                -width,
                ringX,
                width,
                width,
                ringX,
                -width,
                width,
                ringX,
                -width,
                -width,
                16 * PIXEL,
                0,
                1,
                16 * PIXEL);
        }

        GL11.glColor4f(1, 1, 1, 1);
        for (int side = 0; side < 4; side++) {
            GL11.glRotatef(90, 1, 0, 0);
            GL11.glNormal3f(0, 0, MODEL_SCALE);
            drawQuad(tessellator, -10, -4, 0, 10, -4, 0, 10, 4, 0, -10, 4, 0, 0, 0, 14 * PIXEL, 7 * PIXEL);
        }
    }

    private static void drawQuad(Tessellator tessellator, double x1, double y1, double z1, double x2, double y2,
        double z2, double x3, double y3, double z3, double x4, double y4, double z4, double minU, double minV,
        double maxU, double maxV) {
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x1, y1, z1, minU, minV);
        tessellator.addVertexWithUV(x2, y2, z2, maxU, minV);
        tessellator.addVertexWithUV(x3, y3, z3, maxU, maxV);
        tessellator.addVertexWithUV(x4, y4, z4, minU, maxV);
        tessellator.draw();
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }
}
