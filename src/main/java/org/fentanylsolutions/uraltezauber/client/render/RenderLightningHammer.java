package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/** Opaque, normally lit hammer geometry. The UV layout matches the attributed Redux texture. */
public final class RenderLightningHammer extends Render {

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        GL11.glPushMatrix();
        try {
            // The reference swings around the handle-side origin, in the head's broad plane.
            // Keep the head band's bottom on the surface when it returns to its resting pose.
            GL11.glTranslated(x, y + 25 / 16D, z);
            GL11.glRotatef(180, 0, 0, 1);
            GL11.glRotatef(yaw, 0, 1, 0);
            if (entity instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityLightningHammer hammer)
                GL11.glRotatef(hammer.spinAngle(partial), 0, 0, 1);
            bindTexture(ModelLightningHammer.TEXTURE);
            ModelLightningHammer.INSTANCE.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ModelLightningHammer.TEXTURE;
    }
}
