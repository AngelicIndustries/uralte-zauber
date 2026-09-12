package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntityIceBarrier;
import org.lwjgl.opengl.GL11;

/** Layered ice crystals using vanilla ice alpha in the shared depth-tested translucent pass. */
public final class RenderIceBarrier extends Render implements SoftProjectileRenderPass.Renderer {

    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft:textures/blocks/ice.png");
    private final ModelRenderer outer, inner;

    public RenderIceBarrier() {
        var model = new ModelBase() {};
        model.textureWidth = model.textureHeight = 64;
        outer = new ModelRenderer(model, 0, 0);
        outer.setTextureSize(64, 64);
        outer.addBox(-14.5F, -14.5F, -1.5F, 29, 29, 3);
        inner = new ModelRenderer(model, 0, 32);
        inner.setTextureSize(64, 64);
        inner.addBox(-9, -9, -4, 18, 18, 8);
        outer.rotateAngleZ = inner.rotateAngleZ = (float) Math.PI / 4;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        var barrier = (EntityIceBarrier) entity;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_POLYGON_BIT);
        try {
            float scale = barrier.getScale();
            GL11.glTranslated(
                barrier.posX - RenderManager.renderPosX,
                barrier.posY - RenderManager.renderPosY + barrier.extensionOffset(partial) - 0.23 * scale,
                barrier.posZ - RenderManager.renderPosZ);
            GL11.glRotatef(-barrier.rotationYaw, 0, 1, 0);
            GL11.glScalef(scale, scale, scale);
            bindTexture(TEXTURE);
            // Closed cuboids need their back faces composited before their front faces.
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glCullFace(GL11.GL_FRONT);
            renderModels();
            GL11.glCullFace(GL11.GL_BACK);
            renderModels();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private void renderModels() {
        GL11.glColor4f(1, 1, 1, 1);
        outer.render(1 / 16F);
        inner.render(1 / 16F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
