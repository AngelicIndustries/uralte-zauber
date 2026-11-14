package org.fentanylsolutions.uraltezauber.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.magic.MagicDraw;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.lwjgl.input.Mouse;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The stats a player never sees, in the top right corner while the debug numbers are on, folded to a single heading.
 * With chat open, a click on the heading folds or unfolds them, and a click on a stat puts the command that sets it,
 * with its current value, in the chat. Reserve, stamina and mental health show as numbers beside their bars instead.
 */
public final class MagicDebugOverlay {

    private static final MagicDebugOverlay INSTANCE = new MagicDebugOverlay();
    /** Forge draws the right-hand debug lines this far apart, from this far down, this far from the edge. */
    private static final int LINE_HEIGHT = 10, TOP = 2, MARGIN = 10;

    private boolean folded = true;
    private boolean leftWasDown;
    /** The lines drawn this frame that take a click, with where they are. */
    private final List<Line> lines = new ArrayList<>();

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void onText(RenderGameOverlayEvent.Text event) {
        lines.clear();
        Minecraft minecraft = Minecraft.getMinecraft();
        MagicStats stats = minecraft.thePlayer == null ? null : MagicStats.get(minecraft.thePlayer);
        if (stats == null || !stats.isWatching() || minecraft.gameSettings.showDebugInfo) return;
        Writer writer = new Writer(event.right, event.resolution.getScaledWidth(), minecraft);
        writer.add("§dUZ stats §7" + (folded ? "[+]" : "[-]"), "");
        if (folded) return;
        writer.add(
            String.format(Locale.ROOT, "capacity %.1f", stats.getCapacity()),
            set("capacity", stats.getCapacity()));
        writer
            .add(String.format(Locale.ROOT, "outflow %.2f/t", stats.getOutflow()), set("outflow", stats.getOutflow()));
        writer.add(String.format(Locale.ROOT, "inflow %.3f/t", stats.getInflow()), set("inflow", stats.getInflow()));
        writer.add(
            String.format(Locale.ROOT, "efficiency %.2f", stats.getEfficiency()),
            set("efficiency", stats.getEfficiency()));
        writer.add(
            String.format(Locale.ROOT, "mental strain x%.2f", stats.mentalMultiplier()),
            set("mental", stats.getMental()));
        for (SpellElement element : SpellElement.values()) {
            String name = element.getSerializedName();
            writer.add(
                new String[] { String.format(Locale.ROOT, "%s affinity %.2f", name, stats.getAffinity(element)),
                    String.format(Locale.ROOT, ", flow %.2f", stats.getFlow(element)),
                    String.format(Locale.ROOT, ", %.2f/s", stats.getPressure(element)) },
                new String[] { set("affinity " + name, stats.getAffinity(element)),
                    set("flow " + name, stats.getFlow(element)), null });
        }
        double pressing = stats.totalPressure(), takenIn = stats.getInflow() * 20;
        writer.add(
            String.format(
                Locale.ROOT,
                "pressure %.2f/s of %.2f/s%s",
                pressing,
                takenIn,
                pressing > takenIn ? " §cstraining" : ""),
            null);
        MagicDraw.Result draw = stats.getLastDraw();
        if (draw != null) {
            writer.add("last draw: " + stats.getLastDrawLabel(), null);
            writer.add(
                String
                    .format(Locale.ROOT, "need %.1f covered %.1f load %.2f", draw.need(), draw.covered(), draw.load()),
                null);
            writer
                .add(String.format(Locale.ROOT, "drain %.1f short %.1f", draw.staminaDrain(), draw.shortfall()), null);
        }
        if (!stats.getLastRoll()
            .isEmpty()) writer.add("last roll " + stats.getLastRoll(), null);
        ChannelPreview preview = ChannelPreview.current();
        if (preview != null) {
            SpellElement element = preview.definition.getElement();
            writer.add(
                String.format(
                    Locale.ROOT,
                    "shown %s %s: cost %.1f need %.1f of %.1f",
                    preview.definition.getId()
                        .getResourcePath(),
                    java.util.Arrays.toString(preview.shape),
                    preview.profile.baseCost(preview.shape),
                    preview.draw.need(),
                    preview.limit),
                null);
            writer.add(
                String.format(
                    Locale.ROOT,
                    "flow %.2f/t of %.2f/t, wand %.1f/t, load %.2f",
                    stats.flowOf(preview.profile, preview.shape, element),
                    stats.outflow(element),
                    preview.wandLimit / preview.profile.formationTicks(),
                    preview.draw.load()),
                null);
            String blocked = !preview.formable ? " §ccannot form"
                : !preview.affordable ? " §cnot enough mana" : !preview.carried ? " §cwand chokes" : "";
            writer.add(
                String.format(
                    Locale.ROOT,
                    "stamina %.1f, instability %.3f%s",
                    preview.stamina,
                    stats.castInstability(preview.profile, element, preview.draw),
                    blocked),
                null);
        }
    }

    /** The command that sets a stat, with its value as it stands. */
    static String set(String stat, double value) {
        String number = String.format(Locale.ROOT, "%.2f", value)
            .replaceAll("0+$", "")
            .replaceAll("\\.$", "");
        return "/uzmagic set " + stat + " " + number;
    }

    /** With chat open, a click on the heading folds or unfolds the stats; one on a stat fills in its command. */
    @SubscribeEvent
    public void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        boolean leftDown = Mouse.isButtonDown(0);
        boolean click = leftDown && !leftWasDown;
        leftWasDown = leftDown;
        if (!click || !(event.gui instanceof GuiChat)) return;
        for (Line line : lines) {
            if (event.mouseX < line.x || event.mouseX >= line.x + line.width
                || event.mouseY < line.y
                || event.mouseY >= line.y + LINE_HEIGHT) continue;
            if (line.command.isEmpty()) folded = !folded;
            else Minecraft.getMinecraft()
                .displayGuiScreen(new GuiChat(line.command));
            return;
        }
    }

    /** Adds lines to Forge's right-hand list, noting where those that take a click are drawn. */
    private final class Writer {

        private final List<String> right;
        private final int width;
        private final Minecraft minecraft;

        private Writer(List<String> right, int width, Minecraft minecraft) {
            this.right = right;
            this.width = width;
            this.minecraft = minecraft;
        }

        /** A line; {@code command} is the heading's when empty, and none when {@code null}. */
        private void add(String text, String command) {
            add(new String[] { text }, new String[] { command });
        }

        /** A line in parts, each taking a click for its own command. */
        private void add(String[] parts, String[] commands) {
            String text = String.join("", parts);
            int x = width - minecraft.fontRenderer.getStringWidth(text) - MARGIN, y = TOP + right.size() * LINE_HEIGHT;
            for (int i = 0; i < parts.length; i++) {
                int partWidth = minecraft.fontRenderer.getStringWidth(parts[i]);
                if (commands[i] != null) lines.add(new Line(x, y, partWidth, commands[i]));
                x += partWidth;
            }
            right.add(text);
        }
    }

    private static final class Line {

        private final int x, y, width;
        private final String command;

        private Line(int x, int y, int width, String command) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.command = command;
        }
    }

    private MagicDebugOverlay() {}
}
