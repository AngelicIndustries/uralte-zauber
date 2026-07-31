package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFireSigil;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.lwjgl.opengl.GL11;

/** Full-bright, stationary ground decal used by Fire Sigil. */
public final class RenderFireSigil extends Render {

    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final float ROTATION_DEGREES_PER_TICK = 0.6F;
    private static final float LEVITATION_BASE = 0.035F;
    private static final float LEVITATION_AMPLITUDE = 0.025F;
    private static final float LEVITATION_PERIOD_TICKS = 80;
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/fire_sigil.png");

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityFireSigil sigil = (EntityFireSigil) entity;
        if (!isVisibleToViewer(sigil)) {
            return;
        }
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int alphaFunction = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        float alphaReference = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        GL11.glPushMatrix();
        try {
            bindTexture(TEXTURE);
            float age = sigil.ticksExisted + partialTicks;
            float levitation = LEVITATION_BASE
                + LEVITATION_AMPLITUDE * (float) Math.sin(age * Math.PI * 2 / LEVITATION_PERIOD_TICKS);
            GL11.glTranslated(x, y + levitation, z);
            GL11.glRotatef(age * ROTATION_DEGREES_PER_TICK, 0, 1, 0);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.01F);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            float scale = (float) (sigil.getEffectRadius() * 2 * appearingScale(sigil, partialTicks));
            GL11.glScalef(scale, scale, scale);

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
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glDepthMask(depthWrite);
            GL11.glAlphaFunc(alphaFunction, alphaReference);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL11.GL_BLEND, blending);
            setEnabled(GL11.GL_ALPHA_TEST, alphaTest);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    private static boolean isVisibleToViewer(EntityFireSigil sigil) {
        EntityPlayer viewer = Minecraft.getMinecraft().thePlayer;
        Entity owner = sigil.getSpellOwnerEntity();
        return viewer == null || owner == null
            || owner == viewer
            || !(owner instanceof EntityPlayer)
            || SpellRelations.isAllied(OwnerIdentity.of(owner), OwnerIdentity.of(viewer));
    }

    private static float appearingScale(EntityFireSigil sigil, float partialTicks) {
        float progress = Math.max(0, Math.min(1, (sigil.ticksExisted + partialTicks) / 10));
        return (float) Math.pow(progress, 0.4);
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
