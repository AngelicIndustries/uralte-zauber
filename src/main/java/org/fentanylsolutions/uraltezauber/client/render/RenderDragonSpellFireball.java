package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

public final class RenderDragonSpellFireball extends RenderUnlitCutoutProjectile {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "uraltezauber:textures/entity/dragon_fireball.png");

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected void renderProjectile(Entity entity, float partial) {
        GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
        GL11.glRotatef(
            Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
                : -renderManager.playerViewX,
            1,
            0,
            0);
        var t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(1, 1, 1, 1);
        t.addVertexWithUV(-1, -.5, 0, 0, 1);
        t.addVertexWithUV(1, -.5, 0, 1, 1);
        t.addVertexWithUV(1, 1.5, 0, 1, 0);
        t.addVertexWithUV(-1, 1.5, 0, 0, 0);
        t.draw();
    }
}
