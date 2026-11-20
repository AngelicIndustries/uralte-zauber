package org.fentanylsolutions.uraltezauber.client.gui;

import java.util.Arrays;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.UralteZauber;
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
    /**
     * When a cast was last refused for too little outflux, which flashes the arc red, and when one last fizzled out,
     * which sputters it out in grey.
     */
    private static long flashedAt = Long.MIN_VALUE / 2, sputteredAt = Long.MIN_VALUE / 2;
    private static final double ARC_RADIUS = 24, ARC_THICKNESS = 3, ARC_HALF_SWEEP = Math.toRadians(130);
    private static final double RING_RADIUS = 13, RING_THICKNESS = 2;
    private static final int SEGMENTS = 64;
    private static final float[] WHITE = { 1, 1, 1 };
    private static final ResourceLocation STAT_ICONS = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/channel_stats.png");
    private static final ResourceLocation INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");
    /** The stats with an icon of their own, in the order of their icons, eight to a row. */
    private static final List<String> ICON_KEYS = Arrays.asList(
        "damage",
        "reach",
        "radius",
        "knockback",
        "duration",
        "burn",
        "root",
        "area",
        "strength",
        "lifetime",
        "healing",
        "zombies");
    /**
     * The rows of stats below the crosshair: how far down they start, the gaps between a row's number, icon and bar,
     * and
     * the size of each.
     */
    private static final int ROWS_Y = 30, ICON = 16, ROW_GAP = 3, NUMBER_GAP = 3, STEPS_GAP = 4, STEPS_WIDTH = 48,
        STEPS_HEIGHT = 5;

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
        // Tuning mode fades in and out; a refusal for outflux shows the arc for a moment, red
        float tuning = ChannelControls.tuningAlpha(event.partialTicks), flash = CastCue.fading(flashedAt),
            sputter = CastCue.fading(sputteredAt);
        float alpha = Math.max(tuning, Math.max(flash, sputter));
        if (alpha <= 0.01F) return;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        // The strips wind either way round; the HUD is drawn with back faces culled
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (sputter > 0 && sputter >= flash) drawSputter(cx, cy, sputter, time);
        else drawArc(cx, cy, preview, alpha, time, flash > 0);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        if (tuning > 0.01F) drawRows(minecraft, cx, cy, preview, tuning);

        GL11.glColor4f(1, 1, 1, 1);
    }

    /** Flashes the arc red: a cast was refused, its shape taking more than the mage can push. */
    static void flash() {
        flashedAt = Minecraft.getSystemTime();
    }

    /** Sputters the arc out in grey: a cast fizzled, its mana spent for nothing. */
    static void sputter() {
        sputteredAt = Minecraft.getSystemTime();
    }

    /** The arc in grey, flickering as it fades, broken where the spell gave out. */
    private static void drawSputter(double cx, double cy, float fade, float time) {
        double start = -ARC_HALF_SWEEP, sweep = 2 * ARC_HALF_SWEEP;
        float flicker = (int) (time * 18) % 3 == 0 ? 0.35F : 1;
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLES);
        int pieces = 9;
        for (int piece = 0; piece < pieces; piece++) {
            // Each piece gives out in its turn, from the ends inwards
            float left = fade * pieces - Math.abs(piece - (pieces - 1) / 2F);
            if (left <= 0) continue;
            float alpha = Math.min(1, left) * 0.75F * flicker;
            t.setColorRGBA_F(0.62F, 0.64F, 0.68F, alpha);
            double from = start + sweep * piece / pieces, to = start + sweep * (piece + 0.8) / pieces;
            for (int i = 0; i < 4; i++) {
                double a = from + (to - from) * i / 4, b = from + (to - from) * (i + 1) / 4;
                vertex(t, cx, cy, a, ARC_RADIUS);
                vertex(t, cx, cy, a, ARC_RADIUS + ARC_THICKNESS);
                vertex(t, cx, cy, b, ARC_RADIUS);
                vertex(t, cx, cy, b, ARC_RADIUS);
                vertex(t, cx, cy, a, ARC_RADIUS + ARC_THICKNESS);
                vertex(t, cx, cy, b, ARC_RADIUS + ARC_THICKNESS);
            }
        }
        t.draw();
    }

    /** The arc, open at the bottom, filled clockwise from the lower left. */
    private static void drawArc(double cx, double cy, ChannelPreview preview, float alpha, float time,
        boolean refused) {
        double start = -ARC_HALF_SWEEP, sweep = 2 * ARC_HALF_SWEEP;
        boolean blocked = refused || !preview.draws();
        double filled = Math.min(1, preview.load());
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = start + sweep * i / SEGMENTS;
            // All red: nothing can be cast. Grey past the fill: the cast can, but its target resists what it is aimed
            // to do
            if (blocked) t.setColorRGBA_F(0.55F, 0.04F, 0.03F, 0.6F * alpha);
            else if (preview.disarmBeyond && (double) i / SEGMENTS > filled)
                t.setColorRGBA_F(0.42F, 0.44F, 0.48F, 0.6F * alpha);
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

    /**
     * Below the arc, a row for each stat that tunes: its value, its icon, then a bar of its steps, lit up to the
     * shape's.
     * The row that scrolling tunes now is bright, the other dim. The rows are centred under the crosshair as one block,
     * their icons in a column.
     */
    private static void drawRows(Minecraft minecraft, double cx, double cy, ChannelPreview preview, float alpha) {
        ChannelProfile profile = preview.profile;
        FontRenderer font = minecraft.fontRenderer;
        int tuned = ChannelControls.tunedStat();
        String[] values = new String[profile.statCount()];
        int numbers = 0;
        for (int i = 0; i < profile.statCount(); i++) {
            ChannelProfile.Stat stat = profile.stat(i);
            // A pickaxe shows its tool level itself
            if (stat.steps() <= 1 || stat.item(preview.shape[i]) != null) continue;
            values[i] = stat.brief(preview.shape[i]);
            numbers = Math.max(numbers, font.getStringWidth(values[i]));
        }
        int numberColumn = numbers > 0 ? numbers + NUMBER_GAP : 0;
        int width = numberColumn + ICON + STEPS_GAP + STEPS_WIDTH;
        int iconX = (int) Math.round(cx - width / 2.0) + numberColumn, y = (int) Math.round(cy + ROWS_Y);
        for (int i = 0; i < profile.statCount(); i++) {
            ChannelProfile.Stat stat = profile.stat(i);
            if (stat.steps() <= 1) continue;
            float rowAlpha = alpha * (i == tuned ? 1 : 0.45F);
            if (values[i] != null) font.drawStringWithShadow(
                values[i],
                iconX - NUMBER_GAP - font.getStringWidth(values[i]),
                y + (ICON - font.FONT_HEIGHT) / 2 + 1,
                Math.max(4, Math.round(rowAlpha * 255)) << 24 | 0xFFFFFF);
            GL11.glEnable(GL11.GL_BLEND);
            drawIcon(minecraft, stat, preview.shape[i], iconX, y, rowAlpha);
            drawSteps(
                iconX + ICON + STEPS_GAP,
                y + (ICON - STEPS_HEIGHT) / 2,
                stat.steps(),
                preview.shape[i] + 1,
                rowAlpha);
            y += ICON + ROW_GAP;
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    /**
     * A stat's icon: the item that shows its step, such as a tool level's pickaxe; the status it is how long of; or its
     * own.
     */
    private static void drawIcon(Minecraft minecraft, ChannelProfile.Stat stat, int step, int x, int y, float alpha) {
        drawIcon(minecraft, stat, step, x, y, alpha, WHITE);
    }

    /**
     * A stat's icon, {@code size} across, its own icon tinted so; an item or a status keeps its colours, as on a light
     * page.
     */
    static void drawStatIcon(Minecraft minecraft, ChannelProfile.Stat stat, int step, double x, double y, double size,
        float[] tint) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, 0);
        GL11.glScaled(size / ICON, size / ICON, 1);
        drawIcon(minecraft, stat, step, 0, 0, 1, tint);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void drawIcon(Minecraft minecraft, ChannelProfile.Stat stat, int step, int x, int y, float alpha,
        float[] tint) {
        GL11.glColor4f(1, 1, 1, alpha);
        Item item = stat.item(step);
        Potion status = stat.status();
        if (item != null) {
            IIcon icon = item.getIconFromDamage(0);
            if (icon == null) return;
            minecraft.getTextureManager()
                .bindTexture(TextureMap.locationItemsTexture);
            quad(x, y, ICON, ICON, icon.getMinU(), icon.getMinV(), icon.getMaxU(), icon.getMaxV());
        } else if (status != null) {
            // Statuses are drawn 18 across, as in the inventory
            if (status.hasStatusIcon()) {
                int index = status.getStatusIconIndex();
                minecraft.getTextureManager()
                    .bindTexture(INVENTORY);
                double u = index % 8 * 18 / 256.0, v = (198 + index / 8 * 18) / 256.0;
                quad(x - 1, y - 1, 18, 18, u, v, u + 18 / 256.0, v + 18 / 256.0);
            }
            status.renderInventoryEffect(x - 7, y - 8, new PotionEffect(status.id, 0), minecraft);
        } else {
            int index = ICON_KEYS.indexOf(stat.key());
            if (index < 0) return;
            minecraft.getTextureManager()
                .bindTexture(STAT_ICONS);
            smooth();
            GL11.glColor4f(tint[0], tint[1], tint[2], alpha);
            double u = index % 8 / 8.0, v = index / 8 / 2.0;
            quad(x, y, ICON, ICON, u, v, u + 1 / 8.0, v + 1 / 2.0);
        }
    }

    /** The bound texture filtered smoothly: the icons are drawn finer than their pixels, as vector art. */
    static void smooth() {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
    }

    private static void quad(double x, double y, double width, double height, double minU, double minV, double maxU,
        double maxV) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + height, 0, minU, maxV);
        t.addVertexWithUV(x + width, y + height, 0, maxU, maxV);
        t.addVertexWithUV(x + width, y, 0, maxU, minV);
        t.addVertexWithUV(x, y, 0, minU, minV);
        t.draw();
    }

    /** A bar cut into the stat's steps, the first {@code lit} of them white. */
    private static void drawSteps(int x, int y, int steps, int lit, float alpha) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        double gap = steps <= 24 ? 1 : 0, width = (STEPS_WIDTH - gap * (steps - 1)) / steps;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int i = 0; i < steps; i++) {
            double left = x + i * (width + gap);
            if (i < lit) t.setColorRGBA_F(1, 1, 1, 0.95F * alpha);
            else t.setColorRGBA_F(0, 0, 0, 0.35F * alpha);
            t.addVertex(left, y + STEPS_HEIGHT, 0);
            t.addVertex(left + width, y + STEPS_HEIGHT, 0);
            t.addVertex(left + width, y, 0);
            t.addVertex(left, y, 0);
        }
        t.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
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

    private ChannelIndicator() {}
}
