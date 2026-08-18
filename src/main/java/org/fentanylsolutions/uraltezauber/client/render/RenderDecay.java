package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDecay;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Full-bright ground decal using Decay's ten official texture variants. */
@SideOnly(Side.CLIENT)
public final class RenderDecay extends Render {

    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final int APPEAR_TICKS = 10;
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[10];

    static {
        for (int index = 0; index < TEXTURES.length; index++) {
            TEXTURES[index] = new ResourceLocation(UralteZauber.MODID, "textures/entity/decay/decay_" + index + ".png");
        }
    }

    public RenderDecay() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (ShaderPackCompatibility.isShadowPass()) {
            return;
        }
        EntityDecay decay = (EntityDecay) entity;
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            bindTexture(TEXTURES[decay.getTextureIndex()]);
            GL11.glTranslated(x, y + 0.01, z);
            float scale = 2 * smoothScale(decay, partialTicks);
            GL11.glScalef(scale, scale, scale);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.01F);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);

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
        } finally {
            GL11.glPopMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopAttrib();
        }
    }

    static float smoothScale(EntityDecay decay, float partialTicks) {
        float age = decay.ticksExisted + partialTicks;
        float scale = Math.min(age / APPEAR_TICKS, (decay.getLifetime() - age) / EntityDecay.DISAPPEAR_TICKS);
        scale = Math.min(scale, decay.getSupportFadeFactor(partialTicks));
        scale = Math.max(0, Math.min(1, scale));
        return (float) Math.pow(scale, 0.4);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURES[((EntityDecay) entity).getTextureIndex()];
    }
}
