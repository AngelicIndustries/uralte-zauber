package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderMagicArrow extends Render {

    private static final float MODEL_SCALE = 0.05625F;

    private final ResourceLocation texture;
    private final boolean blend;
    private final boolean renderEnds;
    private final double length;
    private final double width;
    private final int pixelsLong;
    private final int pixelsWide;

    public RenderMagicArrow(ResourceLocation texture, boolean blend, double length, double width, int pixelsLong,
        int pixelsWide, boolean renderEnds) {
        this.texture = texture;
        this.blend = blend;
        this.length = length;
        this.width = width;
        this.pixelsLong = pixelsLong;
        this.pixelsWide = pixelsWide;
        this.renderEnds = renderEnds;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean rescaleNormal = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
        int sourceBlend = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int destinationBlend = GL11.glGetInteger(GL11.GL_BLEND_DST);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        bindEntityTexture(entity);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            if (blend) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            GL11.glTranslatef((float) x, (float) y, (float) z);
            GL11.glRotatef(
                entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partialTicks - 90,
                0,
                1,
                0);
            GL11.glRotatef(
                entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks,
                0,
                0,
                1);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glRotatef(45, 1, 0, 0);
            GL11.glScalef(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
            GL11.glTranslatef(-4, 0, 0);
            drawModel();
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
        return texture;
    }

    private void drawModel() {
        Tessellator tessellator = Tessellator.instance;
        double maxU = pixelsLong / 32D;
        double maxV = pixelsWide / 32D;
        if (renderEnds) {
            GL11.glNormal3f(MODEL_SCALE, 0, 0);
            drawQuad(
                tessellator,
                -7,
                -width,
                -width,
                -7,
                -width,
                width,
                -7,
                width,
                width,
                -7,
                width,
                -width,
                0,
                5 / 32D,
                5 / 32D,
                10 / 32D);
            GL11.glNormal3f(-MODEL_SCALE, 0, 0);
            drawQuad(
                tessellator,
                -7,
                width,
                -width,
                -7,
                width,
                width,
                -7,
                -width,
                width,
                -7,
                -width,
                -width,
                0,
                5 / 32D,
                5 / 32D,
                10 / 32D);
        }
        for (int side = 0; side < 4; side++) {
            GL11.glRotatef(90, 1, 0, 0);
            GL11.glNormal3f(0, 0, MODEL_SCALE);
            drawQuad(
                tessellator,
                -length,
                -width,
                0,
                length,
                -width,
                0,
                length,
                width,
                0,
                -length,
                width,
                0,
                0,
                0,
                maxU,
                maxV);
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
