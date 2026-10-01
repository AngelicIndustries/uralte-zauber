package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntityZombiePortal;
import org.lwjgl.opengl.GL11;

/** Depth-tested, double-sided portal and smoky red spirals. No hidden occlusion geometry. */
public final class RenderZombiePortal extends Render implements SoftProjectileRenderPass.Renderer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "uraltezauber:textures/entity/zombie_spawner.png");

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        EntityZombiePortal portal = (EntityZombiePortal) entity;
        float fade = portal.appearance(partial), age = portal.ticksExisted + partial;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                portal.posX - RenderManager.renderPosX,
                portal.posY - RenderManager.renderPosY,
                portal.posZ - RenderManager.renderPosZ);
            GL11.glScaled(fade, fade, fade);
            GL11.glRotatef(age * 2, 0, 1, 0);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            bindEntityTexture(entity);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            for (int ring = 0; ring < 16; ring++)
                for (int sector = 0; sector < 64; sector++) for (int corner = 0; corner < 4; corner++) {
                    double r = (ring + (corner == 1 || corner == 2 ? 1 : 0)) / 16.0;
                    double angle = (sector + (corner >= 2 ? 1 : 0)) * Math.PI * 2 / 64;
                    double x = Math.cos(angle) * r, z = Math.sin(angle) * r;
                    t.setColorRGBA_F(1, 1, 1, (float) Math.min(1, (1 - r) * 8));
                    t.addVertexWithUV(x * 2, 0, z * 2, .5 + x * .5, .5 + z * .5);
                }
            t.draw();
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            t.startDrawingQuads();
            for (int band = 0; band < 10; band++)
                for (int step = 0; step < 80; step++) for (int corner = 0; corner < 4; corner++) {
                    double along = (step + (corner >= 2 ? 1 : 0)) / 80.0;
                    double angle = along * Math.PI * 2 + band * 2.4 - age * .006 * (band + 1);
                    double radial = 1.3 + band * .24 + .16 * Math.sin(angle * 3 + age * .02);
                    double across = corner == 1 || corner == 2 ? 1 : -1;
                    double r = radial + across * .16 * Math.sin(Math.PI * along);
                    float alpha = (float) (Math.sin(Math.PI * along) * .16 * (1 - band / 12.0));
                    t.setColorRGBA_F(.15F + band * .009F, .015F, .025F, alpha);
                    t.addVertex(Math.cos(angle) * r, -.1 + .04 * Math.sin(angle * 4), Math.sin(angle) * r);
                }
            t.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
