package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/** Opaque, normally lit hammer geometry. The UV layout matches the attributed Redux texture. */
public final class RenderLightningHammer extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "uraltezauber:textures/entity/lightning_hammer.png");
    private final ModelRenderer[] pieces;

    public RenderLightningHammer() {
        ModelBase model = new ModelBase() {};
        model.textureWidth = model.textureHeight = 64;
        pieces = new ModelRenderer[] { box(model, 0, 0, -10, 12, -6, 20, 12, 12),
            box(model, 0, 24, -2, -2, -2, 4, 14, 4), box(model, 0, 49, -2.5F, -7, -2.5F, 5, 5, 5),
            box(model, 0, 42, -2.5F, 10, -2.5F, 5, 2, 5), box(model, 20, 24, -8, 11, -7, 2, 14, 14),
            box(model, 20, 24, 6, 11, -7, 2, 14, 14) };
    }

    private static ModelRenderer box(ModelBase model, int u, int v, float x, float y, float z, int w, int h, int d) {
        ModelRenderer part = new ModelRenderer(model, u, v);
        part.setTextureSize(64, 64);
        part.addBox(x, y, z, w, h, d);
        return part;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y + 1.5, z);
            GL11.glRotatef(180, 0, 0, 1);
            GL11.glRotatef(yaw, 0, 1, 0);
            bindTexture(TEXTURE);
            for (ModelRenderer part : pieces) part.render(1 / 16F);
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
