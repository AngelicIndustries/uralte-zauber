package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Ports the 1.12 Magic Missile's full-bright, four-sided bolt renderer.
 */
@SideOnly(Side.CLIENT)
public final class RenderMagicMissile extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/magic_missile.png");
    private static final float MODEL_SCALE = 0.05625f;
    private static final double LENGTH = 8;
    private static final double HALF_WIDTH = 4;

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean rescaleNormal = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        bindEntityTexture(entity);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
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

            Tessellator tessellator = Tessellator.instance;
            double maxU = 16 / 32.0;
            double maxV = 9 / 32.0;
            for (int side = 0; side < 4; side++) {
                GL11.glRotatef(90, 1, 0, 0);
                GL11.glNormal3f(0, 0, MODEL_SCALE);
                tessellator.startDrawingQuads();
                tessellator.addVertexWithUV(-LENGTH, -HALF_WIDTH, 0, 0, 0);
                tessellator.addVertexWithUV(LENGTH, -HALF_WIDTH, 0, maxU, 0);
                tessellator.addVertexWithUV(LENGTH, HALF_WIDTH, 0, maxU, maxV);
                tessellator.addVertexWithUV(-LENGTH, HALF_WIDTH, 0, 0, maxV);
                tessellator.draw();
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL12.GL_RESCALE_NORMAL, rescaleNormal);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }
}
