package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellBoulder;
import org.lwjgl.opengl.GL11;

/** Six chunky stone lobes, rolling about their true centre. Uses ordinary world lighting and shadows. */
public final class RenderSpellBoulder extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("uraltezauber:textures/entity/boulder.png");
    private final ModelRenderer[] faces = new ModelRenderer[6];

    public RenderSpellBoulder() {
        ModelBase model = new ModelBase() {};
        model.textureWidth = 64;
        model.textureHeight = 32;
        for (int i = 0; i < 6; i++) {
            faces[i] = new ModelRenderer(model, 0, 0);
            faces[i].addBox(-11, -11, 11, 22, 22, 8);
        }
        faces[1].rotateAngleY = (float) Math.PI / 2;
        faces[2].rotateAngleY = (float) Math.PI;
        faces[3].rotateAngleY = (float) -Math.PI / 2;
        faces[4].rotateAngleX = (float) Math.PI / 2;
        faces[5].rotateAngleX = (float) -Math.PI / 2;
        shadowSize = 1.1F;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntitySpellBoulder rock = (EntitySpellBoulder) entity;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glTranslated(x, y + rock.height / 2, z);
            GL11.glRotatef(-yaw, 0, 1, 0);
            GL11.glRotatef(rock.prevRotationPitch + (rock.rotationPitch - rock.prevRotationPitch) * partial, 1, 0, 0);
            double scale = rock.getRadius() / 1.1875 * Math.min(1, (rock.ticksExisted + partial) / 10);
            GL11.glScaled(scale, scale, scale);
            GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            GL11.glColor4f(1, 1, 1, 1);
            bindEntityTexture(entity);
            for (ModelRenderer face : faces) face.render(1F / 16);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
