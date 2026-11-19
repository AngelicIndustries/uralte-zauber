package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.client.input.ChannelControls;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Around the crosshair in tuning mode, faded in and out with it: an arc that spans the mage's outflux for the spell's
 * element, filled by the share of it each tick of the shape takes. The fill reddens with the share of the mage's
 * stamina the cast would cost, and pulses when stamina would not cover it and health would pay. A shape beyond the
 * outflux, or the reserve, shows only a red arc. While debugging, the stats show beside it. The impact preview shows
 * the spell's size, and the wand's crystal how far it is tuned.
 */
public final class ChannelIndicator {

    private static final ChannelIndicator INSTANCE = new ChannelIndicator();
    private static final double ARC_RADIUS = 24, ARC_THICKNESS = 3, ARC_HALF_SWEEP = Math.toRadians(130);
    private static final double RING_RADIUS = 13, RING_THICKNESS = 2;
    /** Where the debug stat lines start, right of the crosshair, past the arc. */
    private static final double STATS_X = 34, STATS_Y = -10;
    private static final int SEGMENTS = 64;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        // Not the crosshair's own event: mods such as Shoulder Surfing cancel it to draw their own crosshair
        if (event.type != ElementType.ALL) return;
        ChannelPreview preview = ChannelPreview.current();
        Minecraft minecraft = Minecraft.getMinecraft();
        if (preview == null) return;
        double cx = event.resolution.getScaledWidth() / 2.0, cy = event.resolution.getScaledHeight() / 2.0;
        float time = (minecraft.ingameGUI.getUpdateCounter() + event.partialTicks) / 20F;
        // Tuning mode fades in and out
        float alpha = ChannelControls.tuningAlpha(event.partialTicks);
        if (alpha <= 0.01F) return;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        // The strips wind either way round; the HUD is drawn with back faces culled
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        drawArc(cx, cy, preview, alpha, time);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);

        // The numbers are for debugging; players read the shape from the impact preview and the wand
        if (preview.stats.isWatching() && alpha > 0.1F) {
            GL11.glEnable(GL11.GL_BLEND);
            drawStats(minecraft.fontRenderer, preview, cx + STATS_X, cy + STATS_Y, alpha);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** The arc, open at the bottom, filled clockwise from the lower left. */
    private static void drawArc(double cx, double cy, ChannelPreview preview, float alpha, float time) {
        double start = -ARC_HALF_SWEEP, sweep = 2 * ARC_HALF_SWEEP;
        boolean blocked = !preview.draws();
        double filled = Math.min(1, preview.load());
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = start + sweep * i / SEGMENTS;
            // All red: nothing can be cast. Red past the fill: the cast can, but not what it is aimed to do
            if (blocked || preview.disarmBeyond && (double) i / SEGMENTS > filled)
                t.setColorRGBA_F(0.55F, 0.04F, 0.03F, 0.6F * alpha);
            else t.setColorRGBA_F(0, 0, 0, 0.35F * alpha);
            vertex(t, cx, cy, angle, ARC_RADIUS - 1);
            vertex(t, cx, cy, angle, ARC_RADIUS + ARC_THICKNESS + 1);
        }
        t.draw();
        if (blocked) return;
        float pulse = preview.hurts() ? 0.6F + 0.4F * (float) Math.sin(time * Math.PI * 4) : 1;
        if (filled > 0) {
            int segments = Math.max(2, (int) Math.ceil(SEGMENTS * filled));
            double stamina = Math.max(1.0E-9, preview.stats.getStamina());
            t.startDrawing(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= segments; i++) {
                double position = filled * i / segments;
                float[] color = color(preview.staminaAt(position) / stamina);
                t.setColorRGBA_F(color[0], color[1], color[2], 0.95F * alpha * pulse);
                double angle = start + sweep * position;
                vertex(t, cx, cy, angle, ARC_RADIUS);
                vertex(t, cx, cy, angle, ARC_RADIUS + ARC_THICKNESS);
            }
            t.draw();
        }
    }

    /** White, reddening with the share of the mage's stamina a cast would take, fully red at all of it. */
    static float[] color(double share) {
        float red = (float) Math.max(0, Math.min(1, share));
        return new float[] { 1, 1 - 0.88F * red, 1 - 0.92F * red };
    }

    /** A point on a circle, with angle 0 straight up and growing clockwise. */
    private static void vertex(Tessellator t, double cx, double cy, double angle, double radius) {
        t.addVertex(cx + Math.sin(angle) * radius, cy - Math.cos(angle) * radius, 0);
    }

    /** One line per stat, left-aligned, each saying how it is tuned. */
    private static void drawStats(FontRenderer font, ChannelPreview preview, double left, double top, float alpha) {
        int fade = Math.max(4, Math.round(alpha * 255)) << 24;
        ChannelProfile profile = preview.profile;
        int x = (int) left, y = (int) top;
        int color = !preview.draws() || preview.load() > 1 ? 0xFF6050 : 0xFFFFFF;
        for (int i = 0; i < profile.statCount(); i++) {
            String line = profile.stat(i)
                .describe(preview.shape[i]);
            font.drawStringWithShadow(line, x, y, color | fade);
            y += font.FONT_HEIGHT + 1;
        }
    }

    private ChannelIndicator() {}
}
