package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceSpike;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Original crossed-quad, full-bright Ice Spike renderer with all-face orientation. */
@SideOnly(Side.CLIENT)
public final class RenderIceSpike extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/ice_spike.png");

    public RenderIceSpike() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityIceSpike spike = (EntityIceSpike) entity;
        ForgeDirection facing = spike.getFacing();
        double extension = spike.getExtensionOffset(partialTicks);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                x + facing.offsetX * extension,
                y + facing.offsetY * extension,
                z + facing.offsetZ * extension);
            rotateTo(facing);
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glColor4f(1, 1, 1, 1);
            bindTexture(TEXTURE);
            drawSpike();
        } finally {
            GL11.glPopMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopAttrib();
        }
    }

    private static void rotateTo(ForgeDirection facing) {
        switch (facing) {
            case DOWN -> GL11.glRotatef(180, 1, 0, 0);
            case NORTH -> GL11.glRotatef(-90, 1, 0, 0);
            case SOUTH -> GL11.glRotatef(90, 1, 0, 0);
            case WEST -> GL11.glRotatef(90, 0, 0, 1);
            case EAST -> GL11.glRotatef(-90, 0, 0, 1);
            default -> {
                // UP is the model's native orientation.
            }
        }
    }

    private static void drawSpike() {
        Tessellator tessellator = Tessellator.instance;

        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(0, 0, 0.5, 1, 1);
        tessellator.addVertexWithUV(0, 1, 0.5, 1, 0);
        tessellator.addVertexWithUV(0, 1, -0.5, 0, 0);
        tessellator.addVertexWithUV(0, 0, -0.5, 0, 1);
        tessellator.draw();

        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(0.5, 0, 0, 1, 1);
        tessellator.addVertexWithUV(0.5, 1, 0, 1, 0);
        tessellator.addVertexWithUV(-0.5, 1, 0, 0, 0);
        tessellator.addVertexWithUV(-0.5, 0, 0, 0, 1);
        tessellator.draw();

        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(0, 0, -0.5, 0, 1);
        tessellator.addVertexWithUV(0, 1, -0.5, 0, 0);
        tessellator.addVertexWithUV(0, 1, 0.5, 1, 0);
        tessellator.addVertexWithUV(0, 0, 0.5, 1, 1);
        tessellator.draw();

        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(-0.5, 0, 0, 0, 1);
        tessellator.addVertexWithUV(-0.5, 1, 0, 0, 0);
        tessellator.addVertexWithUV(0.5, 1, 0, 1, 0);
        tessellator.addVertexWithUV(0.5, 0, 0, 1, 1);
        tessellator.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
