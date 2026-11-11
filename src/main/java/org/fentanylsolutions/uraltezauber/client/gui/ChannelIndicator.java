package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.client.input.ChannelControls;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Around the crosshair in tuning mode: an arc of everything the mage can draw at once, filled by what the shape would
 * take (white, then orange, then red towards the edge), and, while debugging, the stats with how each is tuned. The
 * impact preview shows the spell's size, and the wand's crystal how far it is tuned.
 */
public final class ChannelIndicator {

    private static final ChannelIndicator INSTANCE = new ChannelIndicator();
    private static final double ARC_RADIUS = 24, ARC_THICKNESS = 3, ARC_HALF_SWEEP = Math.toRadians(130);
    private static final double RING_RADIUS = 13, RING_THICKNESS = 2;
    /** Where the debug stat lines start, right of the crosshair, past the arc. */
    private static final double STATS_X = 34, STATS_Y = -10;
    private static final int SEGMENTS = 64;
    private static final String[] HINTS = { "uraltezauber.channel.hint.scroll", "uraltezauber.channel.hint.attack",
        "uraltezauber.channel.hint.use" };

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
        boolean charging = ChannelControls.charging();
        float time = (minecraft.ingameGUI.getUpdateCounter() + event.partialTicks) / 20F;

        if (!charging) return;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        // The strips wind either way round; the HUD is drawn with back faces culled
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        drawArc(cx, cy, preview.fill(), 1, time);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);

        // The numbers are for debugging; players read the shape from the impact preview and the wand
        if (preview.stats.isWatching()) drawStats(minecraft.fontRenderer, preview, cx + STATS_X, cy + STATS_Y);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** The arc of what can be drawn at once, open at the bottom, filled clockwise from the lower left. */
    private static void drawArc(double cx, double cy, double fill, float alpha, float time) {
        double start = -ARC_HALF_SWEEP, sweep = 2 * ARC_HALF_SWEEP;
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = start + sweep * i / SEGMENTS;
            t.setColorRGBA_F(0, 0, 0, 0.35F * alpha);
            vertex(t, cx, cy, angle, ARC_RADIUS - 1);
            vertex(t, cx, cy, angle, ARC_RADIUS + ARC_THICKNESS + 1);
        }
        t.draw();
        double filled = Math.min(1, fill);
        boolean over = fill > 1;
        float pulse = over ? 0.6F + 0.4F * (float) Math.sin(time * Math.PI * 4) : 1;
        if (filled > 0) {
            int segments = Math.max(2, (int) Math.ceil(SEGMENTS * filled));
            t.startDrawing(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= segments; i++) {
                double position = filled * i / segments;
                float[] color = over ? new float[] { 1, 0.12F, 0.08F } : gradient(position);
                t.setColorRGBA_F(color[0], color[1], color[2], 0.95F * alpha * pulse);
                double angle = start + sweep * position;
                vertex(t, cx, cy, angle, ARC_RADIUS);
                vertex(t, cx, cy, angle, ARC_RADIUS + ARC_THICKNESS);
            }
            t.draw();
        }
    }

    /** White for most of the way, turning orange, then red at the edge. */
    static float[] gradient(double position) {
        if (position < 0.55) return new float[] { 1, 1, 1 };
        if (position < 0.8) {
            float k = (float) ((position - 0.55) / 0.25);
            return new float[] { 1, 1 - 0.4F * k, 1 - 0.85F * k };
        }
        float k = (float) Math.min(1, (position - 0.8) / 0.2);
        return new float[] { 1, 0.6F - 0.45F * k, 0.15F - 0.05F * k };
    }

    /** A point on a circle, with angle 0 straight up and growing clockwise. */
    private static void vertex(Tessellator t, double cx, double cy, double angle, double radius) {
        t.addVertex(cx + Math.sin(angle) * radius, cy - Math.cos(angle) * radius, 0);
    }

    /** One line per stat, left-aligned, each saying how it is tuned; then how to cast. */
    private static void drawStats(FontRenderer font, ChannelPreview preview, double left, double top) {
        ChannelProfile profile = preview.profile;
        int x = (int) left, y = (int) top;
        int tuned = ChannelControls.tunedStat();
        int color = preview.fill() > 1 ? 0xFF6050 : 0xFFFFFF;
        for (int i = 0; i < profile.statCount(); i++) {
            String line = profile.stat(i)
                .describe(preview.shape[i]);
            String hint = (i == tuned ? "\u00a7e" : "\u00a77") + StatCollector.translateToLocal(HINTS[i]);
            font.drawStringWithShadow(line, x, y, color);
            font.drawStringWithShadow(hint, x + font.getStringWidth(line) + 6, y, 0xFFFFFF);
            y += font.FONT_HEIGHT + 1;
        }
        String cast = "\u00a77" + StatCollector.translateToLocal("uraltezauber.channel.hint.cast");
        font.drawStringWithShadow(cast, x, y + 2, 0xFFFFFF);
    }

    private ChannelIndicator() {}
}
