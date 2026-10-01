package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntityBlackHole;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/** Black event horizon with a continuously flowing violet accretion corona, composited against finished scene depth. */
public final class RenderBlackHole extends Render implements SoftProjectileRenderPass.Renderer {

    private static final SpellSurfaceProgram SURFACE = new SpellSurfaceProgram("black_hole");

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        EntityBlackHole hole = (EntityBlackHole) entity;
        float fade = hole.appearance(partial);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        boolean shader = SURFACE.available();
        int previous = shader ? GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) : 0;
        try {
            GL11.glTranslated(
                hole.posX - RenderManager.renderPosX,
                hole.posY - RenderManager.renderPosY,
                hole.posZ - RenderManager.renderPosZ);
            GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
            GL11.glRotatef(
                Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
                    : -renderManager.playerViewX,
                1,
                0,
                0);
            double size = hole.getRadius() * Math.max(0.001, fade);
            GL11.glScaled(size, size, size);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            if (shader) {
                SURFACE.bind((hole.ticksExisted + partial) / 20F, fade);
                Tessellator t = Tessellator.instance;
                t.startDrawingQuads();
                t.setColorRGBA_F(1, 1, 1, 1);
                t.addVertexWithUV(-1, -1, 0, 0, 0);
                t.addVertexWithUV(1, -1, 0, 1, 0);
                t.addVertexWithUV(1, 1, 0, 1, 1);
                t.addVertexWithUV(-1, 1, 0, 0, 1);
                t.draw();
            } else drawFallback(fade, hole.ticksExisted + partial);
        } finally {
            if (shader) GL20.glUseProgram(previous);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static void drawFallback(float fade, float age) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int ring = 0; ring < 48; ring++)
            for (int sector = 0; sector < 96; sector++) for (int corner = 0; corner < 4; corner++) {
                double r = (ring + (corner == 1 || corner == 2 ? 1 : 0)) / 48.0;
                double angle = (sector + (corner >= 2 ? 1 : 0)) * Math.PI * 2 / 96;
                float edge = (float) Math.exp(-Math.pow((r - 0.46) / 0.075, 2));
                float shimmer = (float) (0.75 + 0.25 * Math.sin(angle * 7 - age * 0.13 + r * 40));
                t.setColorRGBA_F(
                    edge * 0.65F * shimmer,
                    edge * 0.18F,
                    edge * shimmer,
                    fade * (r < 0.42 ? 1 : (float) Math.exp(-Math.pow((r - 0.42) / 0.17, 2))));
                t.addVertex(Math.cos(angle) * r, Math.sin(angle) * r, 0);
            }
        t.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
