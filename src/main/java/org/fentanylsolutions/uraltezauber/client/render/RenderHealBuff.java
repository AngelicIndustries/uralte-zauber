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

    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/particle/buff.png");
    private static final float RADIUS = 0.6F;
    private static final float HALF_HEIGHT = 0.42F;
    private static final float HALO_SCALE = 1.08F;
    private static final float CORE_SCALE = 0.985F;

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
        float visibleAlpha = Math.max(0, alpha);

        if (effect.getCustomColor() >= 0) {
            float red = (effect.getCustomColor() >> 16 & 255) / 255F;
            float green = (effect.getCustomColor() >> 8 & 255) / 255F;
            float blue = (effect.getCustomColor() & 255) / 255F;
            drawHelixLayer(
                effect,
                lowerV,
                upperV,
                RADIUS * HALO_SCALE,
                HALF_HEIGHT * HALO_SCALE,
                red * 0.65F,
                green * 0.65F,
                blue * 0.65F,
                visibleAlpha * 0.35F);
            drawHelixLayer(effect, lowerV, upperV, RADIUS, HALF_HEIGHT, red, green, blue, visibleAlpha * 0.85F);
            drawHelixLayer(
                effect,
                lowerV,
                upperV,
                RADIUS * CORE_SCALE,
                HALF_HEIGHT * CORE_SCALE,
                red + (1 - red) * 0.55F,
                green + (1 - green) * 0.55F,
                blue + (1 - blue) * 0.55F,
                visibleAlpha * 0.65F);
            return;
        }

        drawHelixLayer(
            effect,
            lowerV,
            upperV,
            RADIUS * HALO_SCALE,
            HALF_HEIGHT * HALO_SCALE,
            1,
            0.65F,
            0.08F,
            visibleAlpha * 0.35F);
        drawHelixLayer(effect, lowerV, upperV, RADIUS, HALF_HEIGHT, 1, 1, 0.3F, visibleAlpha * 0.85F);
        drawHelixLayer(
            effect,
            lowerV,
            upperV,
            RADIUS * CORE_SCALE,
            HALF_HEIGHT * CORE_SCALE,
            1,
            1,
            0.8F,
            visibleAlpha * 0.65F);
    }

    private static void drawHelixLayer(EntityHealBuffFX effect, float lowerV, float upperV, float radius,
        float halfHeight, float red, float green, float blue, float alpha) {
        float xRadius = effect.isMirrored() ? -radius : radius;

        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL11.GL_TRIANGLE_STRIP);
        tessellator.setBrightness(FULL_BRIGHTNESS);
        tessellator.setColorRGBA_F(red, green, blue, alpha);
        tessellator.addVertexWithUV(-xRadius, -halfHeight, -radius, 0, upperV);
        tessellator.addVertexWithUV(-xRadius, halfHeight, -radius, 0, lowerV);
        tessellator.addVertexWithUV(xRadius, -halfHeight, -radius, 0.25, upperV);
        tessellator.addVertexWithUV(xRadius, halfHeight, -radius, 0.25, lowerV);
        tessellator.addVertexWithUV(xRadius, -halfHeight, radius, 0.5, upperV);
        tessellator.addVertexWithUV(xRadius, halfHeight, radius, 0.5, lowerV);
        tessellator.addVertexWithUV(-xRadius, -halfHeight, radius, 0.75, upperV);
        tessellator.addVertexWithUV(-xRadius, halfHeight, radius, 0.75, lowerV);
        tessellator.addVertexWithUV(-xRadius, -halfHeight, -radius, 1, upperV);
        tessellator.addVertexWithUV(-xRadius, halfHeight, -radius, 1, lowerV);
        tessellator.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
