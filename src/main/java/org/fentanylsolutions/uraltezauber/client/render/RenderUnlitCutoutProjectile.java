package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Unlit post-composite rendering for original, binary-alpha projectile artwork. */
@SideOnly(Side.CLIENT)
public abstract class RenderUnlitCutoutProjectile extends Render implements SoftProjectileRenderPass.Renderer {

    static final float ALPHA_CUTOFF = 0.1F;

    protected RenderUnlitCutoutProjectile() {
        shadowSize = 0;
    }

    @Override
    public final void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public final boolean writesDepth() {
        return true;
    }

    @Override
    public final void renderDeferred(Entity entity, float partialTicks) {
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_POLYGON_BIT);
        GL11.glPushMatrix();
        try {
            // Unlike a soft orb, these textures have no translucent halo. Keep the original cutout
            // and depth writes so crossed bolt faces and overlapping projectiles occlude correctly.
            // This runs AFTER the shader composite, so it cannot punch holes in shader clouds.
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, ALPHA_CUTOFF);
            GL11.glDepthMask(true);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glCullFace(GL11.GL_BACK);
            GL11.glFrontFace(GL11.GL_CCW);
            GL11.glColor4f(1, 1, 1, 1);
            bindEntityTexture(entity);
            GL11.glTranslated(
                relativePosition(entity.lastTickPosX, entity.posX, partialTicks, RenderManager.renderPosX),
                relativePosition(entity.lastTickPosY, entity.posY, partialTicks, RenderManager.renderPosY),
                relativePosition(entity.lastTickPosZ, entity.posZ, partialTicks, RenderManager.renderPosZ));
            renderProjectile(entity, partialTicks);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    protected abstract void renderProjectile(Entity entity, float partialTicks);

    static double relativePosition(double previous, double current, float partialTicks, double camera) {
        return previous + (current - previous) * partialTicks - camera;
    }
}
