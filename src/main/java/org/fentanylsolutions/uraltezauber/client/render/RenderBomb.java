package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Unlit cutout billboard renderer shared by the throwable bombs and Ice Charge. */
@SideOnly(Side.CLIENT)
public final class RenderBomb extends RenderUnlitCutoutProjectile {

    private final ResourceLocation texture;
    private final float scale;

    public RenderBomb(ResourceLocation texture, float scale) {
        this.texture = texture;
        this.scale = scale;
    }

    @Override
    protected void renderProjectile(Entity entity, float partialTicks) {
        GL11.glScalef(scale, scale, scale);
        GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
        float viewPitch = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
            : -renderManager.playerViewX;
        GL11.glRotatef(viewPitch, 1, 0, 0);

        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_F(1, 1, 1, 1);
        tessellator.addVertexWithUV(-0.5, -0.25, 0, 0, 1);
        tessellator.addVertexWithUV(0.5, -0.25, 0, 1, 1);
        tessellator.addVertexWithUV(0.5, 0.75, 0, 1, 0);
        tessellator.addVertexWithUV(-0.5, 0.75, 0, 0, 0);
        tessellator.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }
}
