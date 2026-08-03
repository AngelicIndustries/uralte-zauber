package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Eight-tick first-person flash and FOV pulse used when a player is banished. */
@SideOnly(Side.CLIENT)
public final class BanishBlinkEffect {

    public static final BanishBlinkEffect INSTANCE = new BanishBlinkEffect();

    private static final int DURATION_TICKS = 8;
    private static final ResourceLocation OVERLAY = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/blink_overlay.png");

    private int remainingTicks;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public static void play() {
        if (ClientConfig.enableBlinkEffect) {
            INSTANCE.remainingTicks = DURATION_TICKS;
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player != Minecraft.getMinecraft().thePlayer) {
            return;
        }
        if (!ClientConfig.enableBlinkEffect) {
            remainingTicks = 0;
        } else if (remainingTicks > 0) {
            remainingTicks--;
        }
    }

    @SubscribeEvent
    public void onFovUpdate(FOVUpdateEvent event) {
        if (remainingTicks <= 0) {
            return;
        }
        float progress = Math.max(remainingTicks - 2, 0) / (float) DURATION_TICKS;
        event.newfov = event.fov + progress * progress * 0.7F;
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.HELMET || remainingTicks <= 0) {
            return;
        }

        float alpha = remainingTicks / (float) DURATION_TICKS;
        int width = event.resolution.getScaledWidth();
        int height = event.resolution.getScaledHeight();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
            GL11.glColor4f(1, 1, 1, alpha);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(OVERLAY);
            drawOverlay(width, height);
        } finally {
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static void drawOverlay(int width, int height) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(0, height, -90, 0, 1);
        tessellator.addVertexWithUV(width, height, -90, 1, 1);
        tessellator.addVertexWithUV(width, 0, -90, 1, 0);
        tessellator.addVertexWithUV(0, 0, -90, 0, 0);
        tessellator.draw();
    }

    private BanishBlinkEffect() {}
}
