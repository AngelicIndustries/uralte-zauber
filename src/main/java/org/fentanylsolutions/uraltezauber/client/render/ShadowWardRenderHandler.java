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
import org.fentanylsolutions.uraltezauber.client.audio.ContinuousSpellSounds;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact spinning Shadow Ward plane and eye-height-corrected portal ambience. */
@SideOnly(Side.CLIENT)
public final class ShadowWardRenderHandler {

    public static final ShadowWardRenderHandler INSTANCE = new ShadowWardRenderHandler();

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/shadow_ward.png");
    private static final double HEIGHT_ABOVE_FEET = 1.2;
    private static final double FIRST_PERSON_FORWARD_OFFSET = 1.2;
    private static final double QUAD_DEPTH = -0.5;
    private static final float SCALE = 1.1F;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.theWorld == null || minecraft.isGamePaused()) {
            return;
        }
        for (Object entry : minecraft.theWorld.playerEntities) {
            if (!(entry instanceof EntityPlayer player) || !isActive(player)) {
                continue;
            }
            double velocityX = -1 + 2 * minecraft.theWorld.rand.nextFloat();
            double velocityY = -1 + minecraft.theWorld.rand.nextFloat();
            double velocityZ = -1 + 2 * minecraft.theWorld.rand.nextFloat();
            // Player posY includes yOffset in 1.7. The bounding-box floor is
            // the stable feet anchor used by the equivalent 1.12 eye position.
            minecraft.theWorld.spawnParticle(
                "portal",
                player.posX,
                player.boundingBox.minY + player.getEyeHeight(),
                player.posZ,
                velocityX,
                velocityY,
                velocityZ);
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.theWorld == null || minecraft.thePlayer == null || ShaderPackCompatibility.isShadowPass()) {
            return;
        }

        boolean anyActive = false;
        for (Object entry : minecraft.theWorld.playerEntities) {
            if (entry instanceof EntityPlayer player && isActive(player)) {
                anyActive = true;
                break;
            }
        }
        if (!anyActive) {
            return;
        }

        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try (ShaderPackCompatibility.PhaseScope ignored = ShaderPackCompatibility.enterParticlePhase()) {
            minecraft.entityRenderer.enableLightmap(event.partialTicks);
            configureState();
            minecraft.getTextureManager()
                .bindTexture(TEXTURE);
            for (Object entry : minecraft.theWorld.playerEntities) {
                if (!(entry instanceof EntityPlayer player) || !isActive(player) || !player.isEntityAlive()) {
                    continue;
                }
                boolean firstPerson = player == minecraft.thePlayer && minecraft.gameSettings.thirdPersonView == 0;
                renderWard(player, firstPerson, event.partialTicks);
            }
        } finally {
            minecraft.entityRenderer.disableLightmap(event.partialTicks);
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static boolean isActive(EntityPlayer player) {
        return ContinuousSpellSounds.INSTANCE.isCasting(player.getEntityId(), SpellIds.SHADOW_WARD);
    }

    private static void configureState() {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glCullFace(GL11.GL_BACK);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 1F / 255F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
    }

    private static void renderWard(EntityPlayer player, boolean firstPerson, float partialTicks) {
        double x = interpolate(player.prevPosX, player.posX, partialTicks) - RenderManager.renderPosX;
        double y = interpolate(player.prevPosY, player.posY, partialTicks) - player.yOffset
            + HEIGHT_ABOVE_FEET
            - RenderManager.renderPosY;
        double z = interpolate(player.prevPosZ, player.posZ, partialTicks) - RenderManager.renderPosZ;

        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            if (firstPerson) {
                float yaw = interpolateAngle(player.prevRotationYaw, player.rotationYaw, partialTicks);
                float pitch = interpolateAngle(player.prevRotationPitch, player.rotationPitch, partialTicks);
                GL11.glRotatef(-yaw, 0, 1, 0);
                GL11.glRotatef(pitch, 1, 0, 0);
                GL11.glTranslated(0, 0, FIRST_PERSON_FORWARD_OFFSET);
            } else {
                float bodyYaw = interpolateAngle(player.prevRenderYawOffset, player.renderYawOffset, partialTicks);
                GL11.glRotatef(180, 0, 1, 0);
                GL11.glRotatef(-bodyYaw, 0, 1, 0);
            }
            GL11.glRotatef((player.ticksExisted + partialTicks) * -2, 0, 0, 1);
            GL11.glScalef(SCALE, SCALE, SCALE);
            drawDoubleSidedQuad();
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void drawDoubleSidedQuad() {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(0xF000F0);
        tessellator.addVertexWithUV(-0.5, 0.5, QUAD_DEPTH, 0, 0);
        tessellator.addVertexWithUV(0.5, 0.5, QUAD_DEPTH, 1, 0);
        tessellator.addVertexWithUV(0.5, -0.5, QUAD_DEPTH, 1, 1);
        tessellator.addVertexWithUV(-0.5, -0.5, QUAD_DEPTH, 0, 1);
        tessellator.addVertexWithUV(-0.5, 0.5, QUAD_DEPTH, 0, 0);
        tessellator.addVertexWithUV(-0.5, -0.5, QUAD_DEPTH, 0, 1);
        tessellator.addVertexWithUV(0.5, -0.5, QUAD_DEPTH, 1, 1);
        tessellator.addVertexWithUV(0.5, 0.5, QUAD_DEPTH, 1, 0);
        tessellator.draw();
    }

    private static double interpolate(double previous, double current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    private static float interpolateAngle(float previous, float current, float partialTicks) {
        return previous + MathHelper.wrapAngleTo180_float(current - previous) * partialTicks;
    }

    private ShadowWardRenderHandler() {}
}
