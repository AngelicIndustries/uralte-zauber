package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellTotem;
import org.lwjgl.opengl.GL11;

/** Original animated rune cube, with a smooth geometric flare instead of a cutoff-prone billboard. */
public final class RenderSpellTotem extends Render implements SoftProjectileRenderPass.Renderer {

    private static final ResourceLocation[] FRAMES = new ResourceLocation[14];
    private static final float[][] FACES = { { -1, -1, -1, 1, -1, -1, 1, -1, 1, -1, -1, 1 },
        { -1, 1, 1, 1, 1, 1, 1, 1, -1, -1, 1, -1 }, { 1, 1, -1, 1, 1, 1, 1, -1, 1, 1, -1, -1 },
        { -1, 1, -1, 1, 1, -1, 1, -1, -1, -1, -1, -1 }, { -1, 1, 1, -1, 1, -1, -1, -1, -1, -1, -1, 1 },
        { 1, 1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1 } };
    private static final float[] U = { .5F, .25F, 0, .25F, .5F, .75F };
    static {
        for (int i = 0; i < FRAMES.length; i++)
            FRAMES[i] = new ResourceLocation("uraltezauber:textures/entity/totem/cube_" + i + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return FRAMES[entity.ticksExisted % FRAMES.length];
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        var totem = (EntitySpellTotem) entity;
        float age = totem.ticksExisted + partial, fade = totem.appearance(partial);
        float charge = Math.min(1, totem.getDrained() / 50);
        float r = totem.isRadiant() ? 1 : .7F + .3F * charge;
        float g = totem.isRadiant() ? .84F : .2F * (1 - charge);
        float b = totem.isRadiant() ? .4F : .9F - .6F * charge;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                totem.posX - RenderManager.renderPosX,
                totem.posY + .5 + Math.sin(age * .07) * .045 - RenderManager.renderPosY,
                totem.posZ - RenderManager.renderPosZ);
            float scale = fade * (1 + charge * .3F);
            GL11.glScalef(scale, scale, scale);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glPushMatrix();
            GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
            GL11.glRotatef(
                Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
                    : -renderManager.playerViewX,
                1,
                0,
                0);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            for (int ring = 0; ring < 24; ring++)
                for (int sector = 0; sector < 64; sector++) for (int corner = 0; corner < 4; corner++) {
                    double radius = (ring + (corner == 1 || corner == 2 ? 1 : 0)) / 24.0;
                    double angle = (sector + (corner >= 2 ? 1 : 0)) * Math.PI * 2 / 64;
                    float a = (float) Math.exp(-radius * radius * 9) * (1 - (float) radius) * .8F;
                    t.setColorRGBA_F(r, g, b, a);
                    t.addVertex(Math.cos(angle) * radius * .6, Math.sin(angle) * radius * .6, 0);
                }
            t.draw();
            GL11.glPopMatrix();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            bindEntityTexture(entity);
            GL11.glRotatef(age, 0, 1, 0);
            GL11.glRotatef(60, .7071F, 0, .7071F);
            GL11.glRotatef(age * 2, 0, 1, 0);
            t.startDrawingQuads();
            t.setColorRGBA_F(r, g, b, 1);
            for (int face = 0; face < 6; face++) for (int vertex = 0; vertex < 4; vertex++) {
                float u = U[face] + (vertex == 1 || vertex == 2 ? .25F : 0);
                float v = (face < 2 ? 0 : .5F) + (vertex >= 2 ? .5F : 0);
                t.addVertexWithUV(
                    FACES[face][vertex * 3] * .25,
                    FACES[face][vertex * 3 + 1] * .25,
                    FACES[face][vertex * 3 + 2] * .25,
                    u,
                    v);
            }
            t.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
