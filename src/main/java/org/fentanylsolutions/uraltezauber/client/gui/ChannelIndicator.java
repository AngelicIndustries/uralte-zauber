package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.client.input.ChannelControls;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Around the crosshair for a channelled spell: a ring filling as the use key is held into charge mode. In charge
 * mode: an arc of everything the mage can draw at once, filled by what the shape would take (white, then orange, then
 * red towards the edge), the spell drawn to the right at the size it will have, and its stats beneath, each with how
 * it is tuned. Outside charge mode, the wand's crystal shows how far the spell is tuned instead.
 */
public final class ChannelIndicator {

    private static final ChannelIndicator INSTANCE = new ChannelIndicator();
    private static final double ARC_RADIUS = 24, ARC_THICKNESS = 3, ARC_HALF_SWEEP = Math.toRadians(130);
    private static final double RING_RADIUS = 13, RING_THICKNESS = 2;
    /** The preview's centre, right of the crosshair, past the arc; the stats are aligned under its left edge. */
    private static final double PREVIEW_X = 46, PREVIEW_Y = -6, PREVIEW_SIZE = 10, PREVIEW_MAX = 30;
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

        float entering = ChannelControls.entering(event.partialTicks);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        // The strips wind either way round; the HUD is drawn with back faces culled
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (entering > 0) drawEnteringRing(cx, cy, entering);
        if (charging) drawArc(cx, cy, preview.fill(), 1, time);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);

        if (charging) {
            ChannelProfile profile = preview.profile;
            ResourceLocation picture = profile.previewTexture();
            double size = Math.min(PREVIEW_MAX, PREVIEW_SIZE * profile.previewScale(preview.shape));
            if (picture != null) drawPicture(minecraft, picture, cx + PREVIEW_X, cy + PREVIEW_Y, size, time);
            drawStats(
                minecraft.fontRenderer,
                preview,
                cx + PREVIEW_X - PREVIEW_SIZE / 2,
                cy + PREVIEW_Y + PREVIEW_MAX / 2 + 2);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** A thin ring filling clockwise from the top while the use key is held into charge mode. */
    private static void drawEnteringRing(double cx, double cy, float progress) {
        double eased = 1 - Math.pow(1 - progress, 2);
        ring(cx, cy, RING_RADIUS, RING_THICKNESS, 0, Math.PI * 2, 1, 1, 1, 0.2F);
        ring(cx, cy, RING_RADIUS, RING_THICKNESS, 0, Math.PI * 2 * eased, 1, 1, 1, 0.9F);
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

    private static void ring(double cx, double cy, double radius, double thickness, double from, double sweep, float r,
        float g, float b, float a) {
        if (sweep <= 0) return;
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_STRIP);
        t.setColorRGBA_F(r, g, b, a);
        int segments = Math.max(2, (int) Math.ceil(SEGMENTS * sweep / (Math.PI * 2)));
        for (int i = 0; i <= segments; i++) {
            double angle = from + sweep * i / segments;
            vertex(t, cx, cy, angle, radius);
            vertex(t, cx, cy, angle, radius + thickness);
        }
        t.draw();
    }

    /** A point on a circle, with angle 0 straight up and growing clockwise. */
    private static void vertex(Tessellator t, double cx, double cy, double angle, double radius) {
        t.addVertex(cx + Math.sin(angle) * radius, cy - Math.cos(angle) * radius, 0);
    }

    private static void drawPicture(Minecraft minecraft, ResourceLocation picture, double cx, double cy, double size,
        float time) {
        double half = size / 2 * (1 + 0.04 * Math.sin(time * Math.PI * 2));
        minecraft.getTextureManager()
            .bindTexture(picture);
        GL11.glColor4f(1, 1, 1, 1);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(cx - half, cy + half, 0, 0, 1);
        t.addVertexWithUV(cx + half, cy + half, 0, 1, 1);
        t.addVertexWithUV(cx + half, cy - half, 0, 1, 0);
        t.addVertexWithUV(cx - half, cy - half, 0, 0, 0);
        t.draw();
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
