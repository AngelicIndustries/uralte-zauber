package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntityEmber;
import org.lwjgl.opengl.GL11;

public final class RenderEmber extends RenderUnlitCutoutProjectile {

    private static final ResourceLocation TEXTURE = new ResourceLocation("uraltezauber:textures/entity/ember.png");

    @Override
    protected void renderProjectile(Entity entity, float partial) {
        GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
        GL11.glRotatef(
            Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
                : -renderManager.playerViewX,
            1,
            0,
            0);
        float fade = Math.min(1, ((EntityEmber) entity).remaining(partial) / 30);
        double size = .075 * fade;
        var t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(1, .75F + .25F * fade, fade, 1);
        t.addVertexWithUV(-size, -size, 0, 0, 1);
        t.addVertexWithUV(size, -size, 0, 1, 1);
        t.addVertexWithUV(size, size, 0, 1, 0);
        t.addVertexWithUV(-size, size, 0, 0, 0);
        t.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
