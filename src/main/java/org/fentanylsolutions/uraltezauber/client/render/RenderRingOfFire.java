package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntityRingOfFire;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official full-bright floor glyph and circular vanilla-fire geometry. */
@SideOnly(Side.CLIENT)
public final class RenderRingOfFire extends Render {

    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final int SCALE_ANIMATION_TICKS = 10;
    private static final float HOVER_BASE = 0.04F;
    private static final float HOVER_AMPLITUDE = 0.025F;
    private static final float HOVER_PERIOD_TICKS = 80;
    private static final float ROTATION_DEGREES_PER_TICK = 0.35F;
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/ring_of_fire.png");

    public RenderRingOfFire() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (ShaderPackCompatibility.isShadowPass()) {
            return;
        }
        EntityRingOfFire ring = (EntityRingOfFire) entity;
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            float age = ring.ticksExisted + partialTicks;
            float hover = HOVER_BASE + HOVER_AMPLITUDE * (float) Math.sin(age * Math.PI * 2 / HOVER_PERIOD_TICKS);
            GL11.glTranslated(x, y + hover, z);
            GL11.glRotatef(age * ROTATION_DEGREES_PER_TICK, 0, 1, 0);
            float scale = smoothScale(ring, partialTicks);
            drawGlyph(ring, scale);
            if (scale >= 1) {
                drawFire(ring);
            }
        } finally {
            GL11.glPopMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopAttrib();
        }
    }

    private void drawGlyph(EntityRingOfFire ring, float appearingScale) {
        bindTexture(TEXTURE);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(0, 0.01F, 0);
            GL11.glScalef(ring.width * appearingScale, ring.width * appearingScale, ring.width * appearingScale);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.setBrightness(FULL_BRIGHTNESS);
            tessellator.setColorOpaque_F(1, 1, 1);
            tessellator.setNormal(0, 1, 0);
            tessellator.addVertexWithUV(-0.5, 0, 0.5, 0, 1);
            tessellator.addVertexWithUV(0.5, 0, 0.5, 1, 1);
            tessellator.addVertexWithUV(0.5, 0, -0.5, 1, 0);
            tessellator.addVertexWithUV(-0.5, 0, -0.5, 0, 0);
            tessellator.draw();
            GL11.glDisable(GL11.GL_BLEND);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void drawFire(EntityRingOfFire ring) {
        bindTexture(TextureMap.locationBlocksTexture);
        IIcon icon = Blocks.fire.getFireIcon(0);
        float radiusScale = ring.width / 5;
        int segments = Math.max(1, (int) (16 * radiusScale));
        float radius = 2.3F * radiusScale;
        for (int direction = -1; direction <= 1; direction += 2) {
            for (int segment = 0; segment < segments; segment++) {
                GL11.glPushMatrix();
                try {
                    GL11.glTranslatef(0, 0.05F, 0);
                    GL11.glRotatef(360F / segments * segment, 0, 1, 0);
                    GL11.glTranslatef(0, 0, direction * radius);
                    drawFireQuad(icon);
                } finally {
                    GL11.glPopMatrix();
                }
            }
        }
    }

    private static void drawFireQuad(IIcon icon) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(FULL_BRIGHTNESS);
        tessellator.setColorOpaque_F(1, 1, 1);
        tessellator.addVertexWithUV(0.5, 0, 0, icon.getMaxU(), icon.getMaxV());
        tessellator.addVertexWithUV(-0.5, 0, 0, icon.getMinU(), icon.getMaxV());
        tessellator.addVertexWithUV(-0.5, 1, 0, icon.getMinU(), icon.getMinV());
        tessellator.addVertexWithUV(0.5, 1, 0, icon.getMaxU(), icon.getMinV());
        tessellator.draw();
    }

    static float smoothScale(EntityRingOfFire ring, float partialTicks) {
        float age = ring.ticksExisted + partialTicks;
        float scale = age < SCALE_ANIMATION_TICKS || ring.getLifetime() < 0 ? age / SCALE_ANIMATION_TICKS
            : (ring.getLifetime() - age) / SCALE_ANIMATION_TICKS;
        scale = Math.max(0, Math.min(1, scale));
        return (float) Math.pow(scale, 0.4);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
