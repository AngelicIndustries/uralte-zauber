package industries.angelic.uraltezauber.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiChat;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Mouse;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.magic.MagicDraw;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.config.MagicProgressionConfig;

/**
 * The stats a player never sees, in the top right corner while the debug numbers are on, folded to a single heading.
 * With chat open, a click on the heading folds or unfolds them, and a click on a stat puts the command that sets it,
 * with its current value, in the chat. Reserve, stamina and composure show as numbers beside their bars instead.
 * Drawn as Forge draws its right-hand lines, where those would be, but by itself, so Dashboard's editor can move it;
 * blank lines in Forge's list keep its place there while it is not moved.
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

    /** Days of practice, short: "∞" at or past a master's value. */
    private static String days(double days) {
        return Double.isInfinite(days) ? "∞" : String.format(Locale.ROOT, "%.1f", days);
    }

    @SubscribeEvent
    public void onText(RenderGameOverlayEvent.Text event) {
        lines.clear();
        Minecraft minecraft = Minecraft.getMinecraft();
        MagicStats stats = minecraft.thePlayer == null ? null : MagicStats.get(minecraft.thePlayer);
        if (stats == null || !stats.isWatching() || minecraft.gameSettings.showDebugInfo) return;
        Writer writer = new Writer(minecraft);
        write(writer, stats);
        writer.draw(event);
    }

    /** Whether the stats show: while the player watches their numbers, the debug screen shut. */
    static boolean shown() {
        Minecraft minecraft = Minecraft.getMinecraft();
        MagicStats stats = minecraft.thePlayer == null ? null : MagicStats.get(minecraft.thePlayer);
        return stats != null && stats.isWatching() && !minecraft.gameSettings.showDebugInfo;
    }

    /** The folded heading, for Dashboard's editor. */
    static void drawSample(int[] bounds, int screenWidth, int screenHeight) {
        Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(HEADING + "[+]", bounds[0], bounds[1], 0xFFFFFF);
    }

    private static final String HEADING = "§dUZ stats §7";

    private void write(Writer writer, MagicStats stats) {
        writer.add(HEADING + (folded ? "[+]" : "[-]"), "");
        if (folded) return;
        writer.add(
            String.format(Locale.ROOT, "capacity %.1f", stats.getCapacity()),
            set("capacity", stats.getCapacity()));
        writer.add(
            new String[] { String.format(Locale.ROOT, "outflux %.2f/t", stats.getOutflux()),
                String.format(Locale.ROOT, ", influx %.3f/t", stats.getInflux()) },
            new String[] { set("outflux", stats.getOutflux()), set("influx", stats.getInflux()) });
        writer.add(
            String.format(Locale.ROOT, "composure strain x%.2f", stats.composureMultiplier()),
            set("composure", stats.getComposure()));
        writer.add(
            String.format(
                Locale.ROOT,
                "grown: channel %s, reserve %s days of practice",
                days(stats.channelDays()),
                days(stats.reserveDays())),
            null);
        // Each element practised today joins the line, rather than a line of its own
        StringBuilder practised = new StringBuilder(
            String.format(
                Locale.ROOT,
                "practised today: channel %.2f/%.0f, reserve %.2f/%.0f",
                stats.getChannelTraining(),
                MagicProgressionConfig.channelPracticePerDay,
                stats.getReserveTraining(),
                MagicProgressionConfig.reservePracticePerDay));
        for (MagicElement element : MagicElement.values())
            if (element.playable() && stats.getAffinityTraining(element) > 0.005) practised.append(
                String.format(
                    Locale.ROOT,
                    ", %s %.2f/%.0f",
                    element.getSerializedName(),
                    stats.getAffinityTraining(element),
                    MagicProgressionConfig.affinityPracticePerDay));
        writer.add(practised.toString(), null);
        for (MagicElement element : MagicElement.values()) {
            if (!element.playable()) continue;
            String name = element.getSerializedName();
            writer.add(
                new String[] {
                    String.format(
                        Locale.ROOT,
                        "%s affinity %.2f (%s d)",
                        name,
                        stats.getAffinity(element),
                        days(stats.affinityDays(element))),
                    String.format(Locale.ROOT, ", %.2f/s", stats.getPressure(element)) },
                new String[] { set("affinity " + name, stats.getAffinity(element)), null });
        }
        double pressing = stats.totalPressure(), takenIn = stats.getInflux() * 20;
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
            // The exact toll of the last draw, so the cost knobs can be checked against a number, not a refilling bar
            writer
                .add(
                    String.format(
                        Locale.ROOT,
                        "last draw, %s: %.1f mana at load %.2f, %.1f stamina%s",
                        stats.getLastDrawLabel(),
                        draw.covered(),
                        draw.load(),
                        draw.staminaDrain(),
                        draw.shortfall() > 1.0E-9 ? String.format(Locale.ROOT, ", %.1f mana short", draw.shortfall())
                            : ""),
                    null);
        }
        if (!stats.getLastRoll()
            .isEmpty()) writer.add("last roll " + stats.getLastRoll(), null);
        ChannelPreview preview = ChannelPreview.current();
        if (preview != null) {
            SpellElement element = preview.definition.getElement();
            writer.add(
                String.format(
                    Locale.ROOT,
                    "shown %s notch %d: cost %.1f need %.1f of %.1f",
                    preview.definition.getId()
                        .getResourcePath(),
                    preview.notch,
                    preview.profile.cost(preview.notch),
                    preview.draw.need(),
                    preview.limit),
                null);
            writer.add(
                String.format(
                    Locale.ROOT,
                    "flow %.2f/t of %.2f/t, wand %.1f/t, load %.2f",
                    stats.flowOf(preview.profile, preview.notch, element),
                    stats.outflux(element),
                    preview.conductivity / preview.profile.formationTicks(),
                    preview.draw.load()),
                null);
            String blocked = !preview.fits ? " §cbeyond outflux"
                : !preview.affordable ? " §cnot enough mana" : !preview.conducted ? " §cwand chokes" : "";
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
                || event.mouseY >= line.y + line.height) continue;
            if (line.command.isEmpty()) folded = !folded;
            else Minecraft.getMinecraft()
                .displayGuiScreen(new GuiChat(line.command));
            return;
        }
    }

    /** Gathers the lines, then draws them, noting where those that take a click are drawn. */
    private final class Writer {

        private final Minecraft minecraft;
        private final List<String[]> rows = new ArrayList<>();
        private final List<String[]> commands = new ArrayList<>();

        private Writer(Minecraft minecraft) {
            this.minecraft = minecraft;
        }

        /** A line; {@code command} is the heading's when empty, and none when {@code null}. */
        private void add(String text, String command) {
            add(new String[] { text }, new String[] { command });
        }

        /** A line in parts, each taking a click for its own command. */
        private void add(String[] parts, String[] commands) {
            rows.add(parts);
            this.commands.add(commands);
        }

        /**
         * Below the lines Forge has so far, right-aligned as Forge draws its own. Dashboard moves the heading alone, a
         * box that keeps its size when the stats unfold, so unfolding never moves it; the stats hang from it
         * towards the middle of the screen.
         */
        private void draw(RenderGameOverlayEvent.Text event) {
            FontRenderer font = minecraft.fontRenderer;
            int width = event.resolution.getScaledWidth(), height = event.resolution.getScaledHeight();
            int top = TOP + event.right.size() * LINE_HEIGHT, right = width - MARGIN;
            int headingWidth = font.getStringWidth(String.join("", rows.get(0))), left = right - headingWidth;
            if (!HudSlots.MAGIC_STATS.begin(event.resolution, left, top, headingWidth, LINE_HEIGHT)) return;
            float[] at = HudSlots.MAGIC_STATS.toScreen(left, top);
            boolean unmoved = Math.round(at[0]) == left && Math.round(at[1]) == top && at[2] == 1;
            // Moved to the left half, the stats line up on the heading's left; to the lower half, they stand above it
            boolean leftAligned = at[0] + headingWidth * at[2] / 2 < width / 2F;
            boolean upwards = at[1] + LINE_HEIGHT * at[2] / 2 > height / 2F;
            try {
                for (int row = 0; row < rows.size(); row++) {
                    String[] parts = rows.get(row);
                    String text = String.join("", parts);
                    int x = leftAligned ? left : right - font.getStringWidth(text);
                    int y = row == 0 ? top
                        : upwards ? top - (rows.size() - row) * LINE_HEIGHT : top + row * LINE_HEIGHT;
                    font.drawStringWithShadow(text, x, y, 0xFFFFFF);
                    for (int i = 0; i < parts.length; i++) {
                        int partWidth = font.getStringWidth(parts[i]);
                        String command = commands.get(row)[i];
                        if (command != null) {
                            float[] part = HudSlots.MAGIC_STATS.toScreen(x, y);
                            lines.add(
                                new Line(
                                    Math.round(part[0]),
                                    Math.round(part[1]),
                                    Math.round(partWidth * part[2]),
                                    Math.round(LINE_HEIGHT * part[2]),
                                    command));
                        }
                        x += partWidth;
                    }
                }
            } finally {
                HudSlots.MAGIC_STATS.end();
            }
            // Where it stands in Forge's list, lines others add come below it
            if (unmoved) for (int row = 0; row < rows.size(); row++) event.right.add("");
        }
    }

    private static final class Line {

        private final int x, y, width, height;
        private final String command;

        private Line(int x, int y, int width, int height, String command) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.command = command;
        }
    }

    private MagicDebugOverlay() {}
}
