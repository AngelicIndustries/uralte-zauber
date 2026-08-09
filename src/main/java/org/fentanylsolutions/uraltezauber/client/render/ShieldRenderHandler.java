package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntityShield;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact animated 1.12 force-barrier geometry, rendered after shader clouds. */
@SideOnly(Side.CLIENT)
public final class ShieldRenderHandler {

    public static final ShieldRenderHandler INSTANCE = new ShieldRenderHandler();

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/shield.png");
    private static final double FIRST_PERSON_HEIGHT_ABOVE_FEET = 1.4;
    private static final double THIRD_PERSON_HEIGHT_ABOVE_FEET = 1.3;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.theWorld == null || minecraft.renderViewEntity == null) {
            return;
        }

        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            configureState();
            minecraft.getTextureManager()
                .bindTexture(TEXTURE);
            for (Object loaded : minecraft.theWorld.loadedEntityList) {
                if (!(loaded instanceof EntityShield shield) || shield.isDead) {
                    continue;
                }
                EntityPlayer owner = shield.getOwner();
                if (owner == null) {
                    continue;
                }
                boolean firstPerson = owner == minecraft.thePlayer && minecraft.gameSettings.thirdPersonView == 0;
                renderShield(owner, firstPerson, event.partialTicks);
            }
        } finally {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glLoadIdentity();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static void configureState() {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_SRC_ALPHA);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
    }

    private static void renderShield(EntityPlayer player, boolean firstPerson, float partialTicks) {
        double x = interpolate(player.prevPosX, player.posX, partialTicks) - RenderManager.renderPosX;
        double y = interpolate(player.prevPosY, player.posY, partialTicks) - RenderManager.renderPosY;
        double z = interpolate(player.prevPosZ, player.posZ, partialTicks) - RenderManager.renderPosZ;
        float yaw = firstPerson ? interpolateAngle(player.prevRotationYaw, player.rotationYaw, partialTicks)
            : interpolateAngle(player.prevRenderYawOffset, player.renderYawOffset, partialTicks);
        float pitch = interpolateAngle(player.prevRotationPitch, player.rotationPitch, partialTicks);

        GL11.glPushMatrix();
        try {
            // Unlike 1.12, a 1.7 player's posY includes yOffset and therefore
            // sits at eye height. Convert the official feet-relative anchors
            // before applying them or the whole barrier renders above the head.
            double heightAboveFeet = firstPerson ? FIRST_PERSON_HEIGHT_ABOVE_FEET : THIRD_PERSON_HEIGHT_ABOVE_FEET;
            GL11.glTranslated(x, y - player.yOffset + heightAboveFeet, z);
            GL11.glRotatef(-yaw, 0, 1, 0);
            if (firstPerson) {
                GL11.glRotatef(pitch, 1, 0, 0);
            }
            GL11.glTranslated(0, 0, 1);
            animateTexture(player.ticksExisted + partialTicks);
            drawBarrier();
            resetTextureMatrix();
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void animateTexture(float age) {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glTranslatef(0.5F, 0.5F, 0);
        float scale = 1 - age % 5 / 5 * 0.52F;
        scale *= scale;
        GL11.glScalef(scale, scale, 1);
        GL11.glTranslatef(-0.5F, -0.5F, 0);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    private static void resetTextureMatrix() {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    private static void drawBarrier() {
        double outerWidth = 0.6;
        double outerHeight = 0.7;
        double innerWidth = 0.3;
        double innerHeight = 0.4;
        double depth = 0.2;
        Tessellator tessellator = Tessellator.instance;

        tessellator.startDrawing(GL11.GL_TRIANGLE_STRIP);
        tessellator.setBrightness(0xF000F0);
        vertex(tessellator, -outerWidth, innerHeight, -depth, 0, 0.2, 0, 0, 0);
        vertex(tessellator, -innerWidth, innerHeight, 0, 0.2, 0.2, 200, 200, 255);
        vertex(tessellator, -innerWidth, outerHeight, -depth, 0.2, 0, 0, 0, 0);
        vertex(tessellator, -innerWidth, innerHeight, 0, 0.2, 0.2, 200, 200, 255);
        vertex(tessellator, innerWidth, outerHeight, -depth, 0.8, 0, 0, 0, 0);
        vertex(tessellator, innerWidth, innerHeight, 0, 0.8, 0.2, 200, 200, 255);
        vertex(tessellator, outerWidth, innerHeight, -depth, 1, 0.2, 0, 0, 0);
        vertex(tessellator, innerWidth, innerHeight, 0, 0.8, 0.2, 200, 200, 255);
        vertex(tessellator, outerWidth, -innerHeight, -depth, 1, 0.8, 0, 0, 0);
        vertex(tessellator, innerWidth, -innerHeight, 0, 0.8, 0.8, 200, 200, 255);
        vertex(tessellator, innerWidth, -outerHeight, -depth, 0.8, 1, 0, 0, 0);
        vertex(tessellator, innerWidth, -innerHeight, 0, 0.8, 0.8, 200, 200, 255);
        vertex(tessellator, -innerWidth, -outerHeight, -depth, 0.2, 1, 0, 0, 0);
        vertex(tessellator, -innerWidth, -innerHeight, 0, 0.2, 0.8, 200, 200, 255);
        vertex(tessellator, -outerWidth, -innerHeight, -depth, 0, 0.8, 0, 0, 0);
        vertex(tessellator, -innerWidth, -innerHeight, 0, 0.2, 0.8, 200, 200, 255);
        vertex(tessellator, -outerWidth, innerHeight, -depth, 0, 0.2, 0, 0, 0);
        vertex(tessellator, -innerWidth, innerHeight, 0, 0.2, 0.2, 200, 200, 255);
        tessellator.draw();

        tessellator.startDrawing(GL11.GL_TRIANGLE_STRIP);
        tessellator.setBrightness(0xF000F0);
        vertex(tessellator, -innerWidth, innerHeight, 0, 0.2, 0.2, 200, 200, 255);
        vertex(tessellator, innerWidth, innerHeight, 0, 0.8, 0.2, 200, 200, 255);
        vertex(tessellator, -innerWidth, -innerHeight, 0, 0.2, 0.8, 200, 200, 255);
        vertex(tessellator, innerWidth, -innerHeight, 0, 0.8, 0.8, 200, 200, 255);
        tessellator.draw();
    }

    private static void vertex(Tessellator tessellator, double x, double y, double z, double u, double v, int red,
        int green, int blue) {
        tessellator.setColorRGBA(red, green, blue, 255);
        tessellator.addVertexWithUV(x, y, z, u, v);
    }

    private static double interpolate(double previous, double current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    private static float interpolateAngle(float previous, float current, float partialTicks) {
        return previous + MathHelper.wrapAngleTo180_float(current - previous) * partialTicks;
    }

    private ShieldRenderHandler() {}
}
