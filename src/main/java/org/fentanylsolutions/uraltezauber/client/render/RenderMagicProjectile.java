package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Full-bright camera-facing renderer used by Wizardry magic projectiles. */
@SideOnly(Side.CLIENT)
public final class RenderMagicProjectile extends Render {

    private final float scale;
    private final ResourceLocation texture;
    private final boolean blend;

    public RenderMagicProjectile(float scale, ResourceLocation texture, boolean blend) {
        this.scale = scale;
        this.texture = texture;
        this.blend = blend;
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean rescaleNormal = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        GL11.glPushMatrix();
        try {
            bindTexture(texture);
            GL11.glTranslatef((float) x, (float) y, (float) z);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            if (blend) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glScalef(scale, scale, scale);
            GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
            float pitch = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
                : -renderManager.playerViewX;
            GL11.glRotatef(pitch, 1, 0, 0);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.addVertexWithUV(-0.5, -0.25, 0, 0, 1);
            tessellator.addVertexWithUV(0.5, -0.25, 0, 1, 1);
            tessellator.addVertexWithUV(0.5, 0.75, 0, 1, 0);
            tessellator.addVertexWithUV(-0.5, 0.75, 0, 0, 0);
            tessellator.draw();
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL12.GL_RESCALE_NORMAL, rescaleNormal);
            setEnabled(GL11.GL_BLEND, blending);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }
}
