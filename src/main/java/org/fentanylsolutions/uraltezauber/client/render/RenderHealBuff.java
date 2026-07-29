package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.client.entity.EntityHealBuffFX;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderHealBuff extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/particle/buff.png");
    private static final float RADIUS = 0.6F;
    private static final float HALF_HEIGHT = 0.42F;

    public RenderHealBuff() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityHealBuffFX effect = (EntityHealBuffFX) entity;
        float age = effect.ticksExisted + partialTicks;
        float progress = age / EntityHealBuffFX.LIFETIME;
        float alpha = age > EntityHealBuffFX.LIFETIME / 2F ? 2 - 2 * progress : 1;
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_LIGHTING_BIT
                | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glTranslated(x, y, z);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDepthMask(false);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_ADD);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            bindTexture(TEXTURE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);

            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPushMatrix();
            GL11.glLoadIdentity();
            GL11.glTranslatef(-2 * progress, 0, 0);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);

            drawHelix(effect, progress, alpha);

            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static void drawHelix(EntityHealBuffFX effect, float progress, float alpha) {
        float lowerV = 0.875F - 0.125F * MathHelper.floor_float(progress * 8 - 0.000001F);
        float upperV = lowerV + 0.125F;
        float xRadius = effect.isMirrored() ? -RADIUS : RADIUS;

        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL11.GL_TRIANGLE_STRIP);
        tessellator.setColorRGBA_F(1, 1, 0.3F, Math.max(0, alpha));
        tessellator.addVertexWithUV(-xRadius, -HALF_HEIGHT, -RADIUS, 0, upperV);
        tessellator.addVertexWithUV(-xRadius, HALF_HEIGHT, -RADIUS, 0, lowerV);
        tessellator.addVertexWithUV(xRadius, -HALF_HEIGHT, -RADIUS, 0.25, upperV);
        tessellator.addVertexWithUV(xRadius, HALF_HEIGHT, -RADIUS, 0.25, lowerV);
        tessellator.addVertexWithUV(xRadius, -HALF_HEIGHT, RADIUS, 0.5, upperV);
        tessellator.addVertexWithUV(xRadius, HALF_HEIGHT, RADIUS, 0.5, lowerV);
        tessellator.addVertexWithUV(-xRadius, -HALF_HEIGHT, RADIUS, 0.75, upperV);
        tessellator.addVertexWithUV(-xRadius, HALF_HEIGHT, RADIUS, 0.75, lowerV);
        tessellator.addVertexWithUV(-xRadius, -HALF_HEIGHT, -RADIUS, 1, upperV);
        tessellator.addVertexWithUV(-xRadius, HALF_HEIGHT, -RADIUS, 1, lowerV);
        tessellator.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
