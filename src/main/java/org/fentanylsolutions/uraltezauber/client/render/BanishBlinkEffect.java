package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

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
    private static final int HORIZONTAL_GRADIENT_SEGMENTS = 24;
    private static final int VERTICAL_GRADIENT_SEGMENTS = 16;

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
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            for (int segmentX = 0; segmentX < HORIZONTAL_GRADIENT_SEGMENTS; segmentX++) {
                double left = width * segmentX / (double) HORIZONTAL_GRADIENT_SEGMENTS;
                double right = width * (segmentX + 1) / (double) HORIZONTAL_GRADIENT_SEGMENTS;
                for (int segmentY = 0; segmentY < VERTICAL_GRADIENT_SEGMENTS; segmentY++) {
                    double top = height * segmentY / (double) VERTICAL_GRADIENT_SEGMENTS;
                    double bottom = height * (segmentY + 1) / (double) VERTICAL_GRADIENT_SEGMENTS;
                    addVertex(tessellator, left, bottom, width, height, alpha);
                    addVertex(tessellator, right, bottom, width, height, alpha);
                    addVertex(tessellator, right, top, width, height, alpha);
                    addVertex(tessellator, left, top, width, height, alpha);
                }
            }
            tessellator.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static void addVertex(Tessellator tessellator, double x, double y, int width, int height,
        float effectAlpha) {
        double normalizedX = (x - width / 2.0) / (width / 2.0);
        double normalizedY = (y - height / 2.0) / (height / 2.0);
        double radius = Math.min(1, Math.sqrt(normalizedX * normalizedX + normalizedY * normalizedY));
        float alpha = (float) (Math.pow(radius, 0.45) * effectAlpha);
        tessellator.setColorRGBA_F(1, 0.97F, 1, alpha);
        tessellator.addVertex(x, y, 0);
    }

    private BanishBlinkEffect() {}
}
