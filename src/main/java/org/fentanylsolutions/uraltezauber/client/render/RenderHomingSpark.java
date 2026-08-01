package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntityHomingSpark;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws Homing Spark after clouds, with the same additive flare used by the magic-light block. */
@SideOnly(Side.CLIENT)
public final class RenderHomingSpark extends Render {

    private static final ResourceLocation SPARK_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/spark.png");
    private static final ResourceLocation FLARE_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/light/flare.png");
    private static final float SCALE = 0.4F;

    public RenderHomingSpark() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        // Shader pipelines may composite clouds after ordinary entities. The sprite is deferred to the final world
        // pass below, where normal depth testing resolves it against the finished scene without an alpha cutoff.
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.theWorld == null) {
            return;
        }

        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);

            for (Object loadedEntity : minecraft.theWorld.loadedEntityList) {
                if (loadedEntity instanceof EntityHomingSpark spark && !spark.isDead) {
                    renderSpark(spark, event.partialTicks);
                }
            }
        } finally {
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private void renderSpark(EntityHomingSpark spark, float partialTicks) {
        double x = spark.prevPosX + (spark.posX - spark.prevPosX) * partialTicks - RenderManager.renderPosX;
        double y = spark.prevPosY + (spark.posY - spark.prevPosY) * partialTicks - RenderManager.renderPosY;
        double z = spark.prevPosZ + (spark.posZ - spark.prevPosZ) * partialTicks - RenderManager.renderPosZ;

        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glScalef(SCALE, SCALE, SCALE);
            GL11.glRotatef(180 - RenderManager.instance.playerViewY, 0, 1, 0);
            float pitch = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2
                ? RenderManager.instance.playerViewX
                : -RenderManager.instance.playerViewX;
            GL11.glRotatef(pitch, 1, 0, 0);

            bindTexture(FLARE_TEXTURE);
            drawCenteredLayer(0.25F, 0.9F, 1, 0.72F, 1.45F);
            bindTexture(SPARK_TEXTURE);
            drawSparkLayer(1, 1, 1, 1);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void drawSparkLayer(float red, float green, float blue, float alpha) {
        GL11.glColor4f(red, green, blue, alpha);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(0xF000F0);
        tessellator.addVertexWithUV(-0.5, -0.25, 0, 0, 1);
        tessellator.addVertexWithUV(0.5, -0.25, 0, 1, 1);
        tessellator.addVertexWithUV(0.5, 0.75, 0, 1, 0);
        tessellator.addVertexWithUV(-0.5, 0.75, 0, 0, 0);
        tessellator.draw();
    }

    private static void drawCenteredLayer(float red, float green, float blue, float alpha, float size) {
        GL11.glColor4f(red, green, blue, alpha);
        double halfSize = size * 0.5;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(0xF000F0);
        tessellator.addVertexWithUV(-halfSize, 0.25 - halfSize, 0, 0, 1);
        tessellator.addVertexWithUV(halfSize, 0.25 - halfSize, 0, 1, 1);
        tessellator.addVertexWithUV(halfSize, 0.25 + halfSize, 0, 1, 0);
        tessellator.addVertexWithUV(-halfSize, 0.25 + halfSize, 0, 0, 0);
        tessellator.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return SPARK_TEXTURE;
    }
}
