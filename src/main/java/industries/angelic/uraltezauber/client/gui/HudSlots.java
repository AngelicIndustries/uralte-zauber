package industries.angelic.uraltezauber.client.gui;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.ScaledResolution;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.compat.dashboard.DashboardHud;
import industries.angelic.uraltezauber.config.ClientConfig;

/**
 * The HUD's pieces, which Dashboard's HUD editor moves, resizes and hides when it is installed. Each is drawn between
 * its slot's {@link Slot#begin} and {@link Slot#end}; without Dashboard those change nothing. Only
 * {@link DashboardHud} touches Dashboard's classes.
 */
@SideOnly(Side.CLIENT)
public final class HudSlots {

    public static final boolean DASHBOARD = Loader.isModLoaded("dashboard");

    /** Where a piece is drawn when nothing has drawn it at this screen size yet, as x, y, width and height. */
    @FunctionalInterface
    public interface Layout {

        int[] bounds(int screenWidth, int screenHeight);
    }

    /** Draws an example of the piece within {@code bounds}, for the editor while the real one is not showing. */
    @FunctionalInterface
    public interface Sample {

        void draw(int[] bounds, int screenWidth, int screenHeight);
    }

    public static final class Slot {

        private final String id;
        private final Layout layout;
        private Sample sample;
        private BooleanSupplier active = () -> true;
        /** Where it was last drawn, at which screen size. */
        private final int[] drawn = new int[4];
        private int drawnWidth = -1, drawnHeight = -1;
        private boolean shifted;

        private Slot(String id, Layout layout) {
            this.id = id;
            this.layout = layout;
        }

        private Slot sample(Sample sample) {
            this.sample = sample;
            return this;
        }

        private Slot active(BooleanSupplier active) {
            this.active = active;
            return this;
        }

        /** Its id within the mod, as in {@code uraltezauber:<id>} and the lang key of its name. */
        public String id() {
            return id;
        }

        public Sample sample() {
            return sample;
        }

        /** False when the player turned the piece off in the mod's own config. */
        public boolean isActive() {
            return active.getAsBoolean();
        }

        /** Where it is drawn unless the player moved it: where it was last drawn, or its layout before that. */
        public int[] defaultBounds(int screenWidth, int screenHeight) {
            if (drawnWidth == screenWidth && drawnHeight == screenHeight) return drawn.clone();
            return layout.bounds(screenWidth, screenHeight);
        }

        /** {@link #begin(ScaledResolution, int, int, int, int)} where its layout puts it. */
        public boolean begin(ScaledResolution resolution) {
            int[] bounds = layout.bounds(resolution.getScaledWidth(), resolution.getScaledHeight());
            return begin(resolution, bounds[0], bounds[1], bounds[2], bounds[3]);
        }

        /**
         * Call right before drawing the piece at x, y, as wide and high as given; it is moved to where the player put
         * it. False when the player hid it: then skip drawing it, and do not call {@link #end}.
         */
        public boolean begin(ScaledResolution resolution, int x, int y, int width, int height) {
            drawn[0] = x;
            drawn[1] = y;
            drawn[2] = width;
            drawn[3] = height;
            drawnWidth = resolution.getScaledWidth();
            drawnHeight = resolution.getScaledHeight();
            if (!DASHBOARD) return true;
            shifted = DashboardHud.begin(this, resolution);
            return shifted;
        }

        /** Call after drawing it, when {@link #begin} returned true; safe to call either way. */
        public void end() {
            if (shifted) {
                shifted = false;
                DashboardHud.end();
            }
        }

        /** Where a point drawn at x, y between begin and end shows on the screen, as x, y and scale. */
        public float[] toScreen(int x, int y) {
            if (!DASHBOARD) return new float[] { x, y, 1 };
            return DashboardHud.toScreen(this, x, y);
        }
    }

    private static final int BARS_WIDTH = 91, BARS_HEIGHT = 19, BARS_X = 10;

    /** The reserve and stamina bars, right of the centre, above the hunger row. */
    public static final Slot BARS = new Slot(
        "magic_bars",
        (width, height) -> new int[] { width / 2 + BARS_X, height - 49 - 10, BARS_WIDTH, BARS_HEIGHT })
            .sample(MagicHud::drawBarsSample);
    /** The composure brain above the experience level. */
    public static final Slot COMPOSURE = new Slot(
        "composure",
        (width, height) -> new int[] { width / 2 - 8, height - 50, 16, 16 }).sample(MagicHud::drawBrainSample);
    /** The spells kept standing, above the reserve bar. */
    public static final Slot SUSTAINED = new Slot(
        "sustained_spells",
        (width, height) -> new int[] { width / 2 + BARS_X + 1, height - 49 - 20, 60, 9 })
            .sample(SustainedIndicator::drawSample);
    /** The wand's spells, left of the hotbar. */
    public static final Slot WAND = new Slot("wand_hud", WandHud::defaultBounds).sample(WandHud::drawSample)
        .active(() -> ClientConfig.showWandHud);
    /** The charge meter over the crosshair. */
    public static final Slot CHARGE_METER = new Slot("charge_meter", WandHud::chargeMeterBounds)
        .sample(WandHud::drawChargeMeterSample)
        .active(() -> ClientConfig.showChargeMeter);
    /** What the dial's notch gives a channelled spell, below the crosshair. */
    public static final Slot CHANNEL_STATS = new Slot(
        "channel_stats",
        (width, height) -> new int[] { width / 2 - 50, height / 2 + 30, 100, 35 })
            .sample(ChannelIndicator::drawRowsSample);

    /** The debug stats, in the top right corner while the player watches their numbers. */
    public static final Slot MAGIC_STATS = new Slot(
        "magic_stats",
        (width, height) -> new int[] { width - 10 - 60, 2, 60, 10 }).sample(MagicDebugOverlay::drawSample)
            .active(MagicDebugOverlay::shown);

    public static final List<Slot> ALL = Collections
        .unmodifiableList(Arrays.asList(BARS, SUSTAINED, COMPOSURE, WAND, CHARGE_METER, CHANNEL_STATS, MAGIC_STATS));

    /** Hands the pieces to Dashboard's editor, if it is installed. */
    public static void init() {
        if (DASHBOARD) DashboardHud.register(ALL);
    }

    /**
     * Moves what is drawn next as Dashboard's vanilla health row is moved: the hearts of a possessed creature stand in
     * for the player's. False when the player hid the row.
     */
    public static boolean beginHealthRow(ScaledResolution resolution) {
        return !DASHBOARD || DashboardHud.beginVanilla("minecraft:health", resolution);
    }

    public static void endHealthRow() {
        if (DASHBOARD) DashboardHud.endVanilla();
    }

    private HudSlots() {}
}
