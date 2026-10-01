package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellFangs;
import org.lwjgl.opengl.GL11;

/** Solid animated jaws on the original vanilla atlas, with the floor as their stable anchor. */
public final class RenderSpellFangs extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("uraltezauber:textures/entity/fangs.png");
    private final ModelRenderer base, left, right;

    public RenderSpellFangs() {
        var model = new ModelBase() {};
        model.textureWidth = 64;
        model.textureHeight = 32;
        base = new ModelRenderer(model, 0, 0);
        base.addBox(-5, 0, -5, 10, 12, 10);
        left = new ModelRenderer(model, 40, 0);
        left.addBox(0, 0, 0, 4, 14, 8);
        left.rotationPointX = 1.5F;
        left.rotationPointZ = -4;
        right = new ModelRenderer(model, 40, 0);
        right.addBox(0, 0, 0, 4, 14, 8);
        right.rotationPointX = -1.5F;
        right.rotationPointZ = 4;
        right.rotateAngleY = (float) Math.PI;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        float progress = ((EntitySpellFangs) entity).progress(partial);
        if (progress <= 0) return;
        float open = 1 - (float) Math.pow(Math.min(1, progress * 2), 3);
        float rise = (float) ((progress + Math.sin(progress * 2.7)) * .6 * 12);
        float scale = progress > .9F ? (1 - progress) / .1F : 1;
        left.rotateAngleZ = (float) Math.PI - open * .35F * (float) Math.PI;
        right.rotateAngleZ = (float) Math.PI + open * .35F * (float) Math.PI;
        base.rotationPointY = left.rotationPointY = right.rotationPointY = 24 - rise;
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(90 - yaw, 0, 1, 0);
            GL11.glScalef(-2 * scale, -2 * scale, 2 * scale);
            GL11.glTranslatef(0, -.626F, 0);
            bindTexture(TEXTURE);
            base.render(.03125F);
            left.render(.03125F);
            right.render(.03125F);
        } finally {
            GL11.glPopMatrix();
        }
    }
}
