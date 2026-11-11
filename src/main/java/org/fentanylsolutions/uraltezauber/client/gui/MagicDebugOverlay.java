package org.fentanylsolutions.uraltezauber.client.gui;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.magic.MagicDraw;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.lwjgl.input.Mouse;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The stats a player never sees, in the top right corner while the debug numbers are on, folded to a single heading
 * that a click with chat open unfolds. Reserve, stamina and mental health show as numbers beside their bars instead.
 */
public final class MagicDebugOverlay {

    private static final MagicDebugOverlay INSTANCE = new MagicDebugOverlay();
    /** Forge draws the right-hand debug lines this far apart, from this far down, this far from the edge. */
    private static final int LINE_HEIGHT = 10, TOP = 2, MARGIN = 10;

    private boolean folded = true;
    private boolean leftWasDown;
    /** Where the heading was drawn, for the click that folds and unfolds it; width 0 when it was not. */
    private int headingX, headingY, headingWidth;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void onText(RenderGameOverlayEvent.Text event) {
        headingWidth = 0;
        Minecraft minecraft = Minecraft.getMinecraft();
        MagicStats stats = minecraft.thePlayer == null ? null : MagicStats.get(minecraft.thePlayer);
        if (stats == null || !stats.isWatching() || minecraft.gameSettings.showDebugInfo) return;
        List<String> right = event.right;
        String heading = "§dUZ stats §7" + (folded ? "[+]" : "[-]");
        headingWidth = minecraft.fontRenderer.getStringWidth(heading);
        headingX = event.resolution.getScaledWidth() - headingWidth - MARGIN;
        headingY = TOP + right.size() * LINE_HEIGHT;
        right.add(heading);
        if (folded) return;
        right.add(String.format(Locale.ROOT, "throughput %.1f", stats.getThroughput()));
        right.add(String.format(Locale.ROOT, "efficiency %.2f", stats.getEfficiency()));
        right.add(String.format(Locale.ROOT, "mental strain x%.2f", stats.mentalMultiplier()));
        double total = 0;
        for (SpellElement element : SpellElement.values()) {
            double perSecond = stats.getRefill(element);
            total += perSecond;
            right.add(
                String.format(
                    Locale.ROOT,
                    "%s affinity %.2f, refill %.2f/s",
                    element.getSerializedName(),
                    stats.getAffinity(element),
                    perSecond));
        }
        right.add(String.format(Locale.ROOT, "refill %.2f/s", total));
        MagicDraw.Result draw = stats.getLastDraw();
        if (draw != null) {
            right.add("last draw: " + stats.getLastDrawLabel());
            right.add(
                String
                    .format(Locale.ROOT, "need %.1f covered %.1f edge %.2f", draw.need(), draw.covered(), draw.edge()));
            right.add(String.format(Locale.ROOT, "drain %.1f short %.1f", draw.staminaDrain(), draw.shortfall()));
        }
        if (!stats.getLastRoll()
            .isEmpty()) right.add("last roll " + stats.getLastRoll());
        for (Map.Entry<ResourceLocation, int[]> shape : stats.getShapes()
            .entrySet())
            right.add(
                shape.getKey()
                    .getResourcePath() + " shape "
                    + java.util.Arrays.toString(shape.getValue()));
        ChannelPreview preview = ChannelPreview.current();
        if (preview != null) {
            right.add(
                String.format(
                    Locale.ROOT,
                    "shown %s: cost %.1f need %.1f of %.1f",
                    preview.definition.getId()
                        .getResourcePath(),
                    preview.profile.baseCost(preview.shape),
                    preview.draw.need(),
                    preview.limit));
            right.add(
                String.format(
                    Locale.ROOT,
                    "stamina %.1f, instability %.3f",
                    preview.stamina,
                    stats.instability(
                        preview.profile.instability(),
                        preview.profile.shaping(preview.shape),
                        preview.definition.getElement())));
        }
    }

    /** With chat open, a click on the heading folds or unfolds the stats. */
    @SubscribeEvent
    public void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        boolean leftDown = Mouse.isButtonDown(0);
        boolean click = leftDown && !leftWasDown;
        leftWasDown = leftDown;
        if (!click || !(event.gui instanceof GuiChat) || headingWidth == 0) return;
        if (event.mouseX >= headingX && event.mouseX < headingX + headingWidth
            && event.mouseY >= headingY
            && event.mouseY < headingY + LINE_HEIGHT) folded = !folded;
    }

    private MagicDebugOverlay() {}
}
