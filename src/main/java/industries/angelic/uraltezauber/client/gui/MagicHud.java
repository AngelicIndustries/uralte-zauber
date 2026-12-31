package industries.angelic.uraltezauber.client.gui;

import java.util.Random;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.config.ClientConfig;

/**
 * The reserve and stamina bars, each with its icon, above the hunger row (above Luxbound's, when it is there), which
 * fade away a while after the wand is put away; and composure as a brain above the experience level, emptying from the
 * top like a glass. While a channelled spell is shown, the bars pulse over what casting it would take.
 * With the debug overlay on, each shows its numbers, which a right click with chat open offers to fill. And the
 * strain a tiring body is felt as: a red edge to the screen that flashes with every beat, partly staying once the
 * player is badly tired, and a heartbeat heard as stamina runs out.
 */
public final class MagicHud extends Gui {

    private static final MagicHud INSTANCE = new MagicHud();

    private static final ResourceLocation BARS = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/magic_bars.png");
    private static final ResourceLocation HEARTBEAT_IN = new ResourceLocation(UralteZauber.MODID, "magic.heartbeat.in");
    private static final ResourceLocation HEARTBEAT_OUT = new ResourceLocation(
        UralteZauber.MODID,
        "magic.heartbeat.out");
    private static final ResourceLocation ICONS = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/magic_icons.png");
    /**
     * The bars as drawn, ending where the hunger row ends; the texture's are longer, and lend their right ends to
     * these.
     */
    private static final int BAR_WIDTH = 81, BAR_TEXTURE_WIDTH = 90, BAR_END = 3, BAR_HEIGHT = 5, ROW_GAP = 1,
        ROW_HEIGHT = 9, ICON_SIZE = 9;
    private static final int RESERVE_U = 0, STAMINA_U = BAR_TEXTURE_WIDTH, UNDERLAY_V = 9, OVERLAY_V = 14;
    private static final ResourceLocation BRAIN = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/composure_brain.png");
    /** The brain's icon, and the rows of it that are brain: what composure fills, from the bottom. */
    private static final int BRAIN_ICON = 16, BRAIN_TOP = 2, BRAIN_BOTTOM = 14;
    /** How far right of the screen's centre the bars start, clear of the brain above the level number. */
    private static final int BARS_X = 10;
    /** How long the bars take to fade out once they may, and how long they show when the reserve is full again. */
    private static final long BARS_FADE = 1000, FULL_AGAIN = 1500;
    /** How quickly the bars fade in when they appear, in milliseconds. */
    private static final long BARS_FADE_IN = 150;
    /** The chime when the reserve is full again: three rising notes, a tick or two apart. */
    private static final ResourceLocation CHIME = new ResourceLocation("note.pling");
    private static final float[] CHIME_PITCHES = { 1, 1.26F, 1.5F };
    private static final long SLOW_DROP_FLASH = 600, BRUTAL_DROP_FLASH = 1200;
    /** Below these shares of stamina, the edge of the screen reddens, then the heart is heard. */
    private static final double RED_BELOW = 0.4, HEARTBEAT_BELOW = 0.25;
    /** How long each beat's flash takes to fade, as Enhanced Visuals' heartbeat does. */
    private static final int PULSE_TICKS = 12;
    /** From this far into exhaustion, part of the overlay stays, under the flashes. */
    private static final double STEADY_FROM = 0.35;

    private final Random random = new Random();
    private double lastComposure = -1, previousComposure = -1;
    private long flashUntil;
    private boolean brutalDrop;
    private int beatCountdown, outCountdown, pulse;
    private float pulsePeak;
    private double lastStamina = -1;
    /** Until when the bars stay, and the reserve and stamina last seen, whose falling brings them back. */
    private long barsUntil;
    /** When a cast was last refused for too little reserve, which flashes the reserve bar. */
    private static long reserveFlashedAt = Long.MIN_VALUE / 2;
    private double seenReserve = -1, seenStamina = -1;
    /** When the bars last began to show, and how visible they were last frame. */
    private long barsShownAt;
    private float lastBarsAlpha;
    /** Where the debug numbers were drawn this frame, for the fill menu. */
    private final java.util.List<Number> numbers = new java.util.ArrayList<>();
    private Menu menu;
    private boolean rightWasDown, leftWasDown;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    // The four-second portal sound at binding pitch lasts two seconds. Only the first cast sends this cue.
    private static final int SWELL = 40, REVEAL = 18;
    private EntityPlayer awakening;
    private ISound awakeningSound;
    private int elapsed;

    public static void awaken(EntityPlayer player) {
        INSTANCE.awakening = player;
        INSTANCE.elapsed = 0;
        INSTANCE.seenReserve = INSTANCE.seenStamina = -1;
        INSTANCE.playAwakeningSound("portal.trigger", 2);
    }

    private void playAwakeningSound(String sound, float pitch) {
        awakeningSound = new InnerSound(new ResourceLocation(sound), 1, pitch);
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(awakeningSound);
    }

    public static void resetAwakening() {
        if (INSTANCE.awakeningSound != null) {
            Minecraft.getMinecraft()
                .getSoundHandler()
                .stopSound(INSTANCE.awakeningSound);
            INSTANCE.awakeningSound = null;
        }
        INSTANCE.awakening = null;
        INSTANCE.barsUntil = 0;
        INSTANCE.lastBarsAlpha = 0;
    }

    private void tickAwakening(Minecraft mc) {
        if (awakening == null) return;
        if (awakening != mc.thePlayer || !awakening.isEntityAlive()) {
            resetAwakening();
            return;
        }
        if (mc.isGamePaused()) return;
        if (++elapsed == SWELL) {
            playAwakeningSound("random.levelup", 1);
            barsUntil = Minecraft.getSystemTime() + 4500;
            lastBarsAlpha = 1;
        }
        if (elapsed >= SWELL + REVEAL) {
            awakening = null;
            awakeningSound = null;
        }
    }

    private MagicHud() {}

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.type != ElementType.HELMET) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        MagicStats stats = minecraft.thePlayer == null ? null : MagicStats.get(minecraft.thePlayer);
        if (stats == null || stats.getMaxStamina() <= 0) return;
        double depth = Math.max(0, Math.min(1, (RED_BELOW - stats.getStamina() / stats.getMaxStamina()) / RED_BELOW));
        // Two vignettes: a tight one that stays from mid exhaustion on, and a broader one that flashes with each
        // beat, fading as Enhanced Visuals' heartbeat does
        double steady = Math.max(0, (depth - STEADY_FROM) / (1 - STEADY_FROM)) * 0.6;
        double flash = pulsePeak * Math.max(0, pulse - event.partialTicks) / PULSE_TICKS;
        if (steady > 0.005) drawVignette(event.resolution, 0.8, 1.42, (float) steady);
        if (flash > 0.005) drawVignette(event.resolution, 0.35, 1.3, (float) flash);
    }

    private static final int VIGNETTE_COLUMNS = 32, VIGNETTE_ROWS = 18;

    /**
     * A red vignette, clear within {@code inner} of the screen's centre and deepening to {@code alpha} at
     * {@code outer}, both measured as a share of the half-width and half-height; the corners lie at about 1.41.
     */
    private static void drawVignette(ScaledResolution resolution, double inner, double outer, float alpha) {
        int width = resolution.getScaledWidth(), height = resolution.getScaledHeight();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int row = 0; row < VIGNETTE_ROWS; row++) for (int column = 0; column < VIGNETTE_COLUMNS; column++) {
            vignetteVertex(t, column, row, width, height, inner, outer, alpha);
            vignetteVertex(t, column, row + 1, width, height, inner, outer, alpha);
            vignetteVertex(t, column + 1, row + 1, width, height, inner, outer, alpha);
            vignetteVertex(t, column + 1, row, width, height, inner, outer, alpha);
        }
        t.draw();
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void vignetteVertex(Tessellator t, int column, int row, int width, int height, double inner,
        double outer, float alpha) {
        double u = (double) column / VIGNETTE_COLUMNS, v = (double) row / VIGNETTE_ROWS;
        double x = u * 2 - 1, y = v * 2 - 1, distance = Math.sqrt(x * x + y * y);
        double k = Math.max(0, Math.min(1, (distance - inner) / (outer - inner)));
        // Smoothstep, so the edge of the clear centre does not show
        t.setColorRGBA_F(0.7F, 0.03F, 0.02F, (float) (alpha * k * k * (3 - 2 * k)));
        t.addVertex(u * width, v * height, -90);
    }

    /**
     * Drawn as the air row begins, after everyone else's handlers: GeoStrata cancels it to draw its own bubbles, and
     * then no {@code Post(AIR)} comes.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void onRenderBars(RenderGameOverlayEvent.Pre event) {
        if (event.type != ElementType.AIR) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        numbers.clear();
        if (minecraft.thePlayer == null || minecraft.thePlayer.ridingEntity != null
            || !minecraft.playerController.shouldDrawHUD()) return;
        MagicStats stats = MagicStats.get(minecraft.thePlayer);
        if (stats == null) return;
        int centre = event.resolution.getScaledWidth() / 2, height = event.resolution.getScaledHeight();
        int x = centre + BARS_X;
        // Above the rows drawn so far; vanilla's bubbles, in water, come after this and take the next one
        int staminaRow = height - GuiIngameForge.right_height;
        if (!event.isCanceled() && minecraft.thePlayer.isInsideOfMaterial(Material.water)) staminaRow -= 10;
        if (Luxbound.PRESENT) staminaRow -= 2 * (BAR_HEIGHT + ROW_GAP) + ROW_GAP;
        int reserveRow = staminaRow - ROW_HEIGHT - ROW_GAP;
        PlayerSpellData data = PlayerSpellData.get(minecraft.thePlayer);
        float barsAlpha = 0;
        int rise = 0;
        if (awakening == minecraft.thePlayer) {
            float t = Math.max(0, Math.min(1, (elapsed - SWELL + event.partialTicks) / REVEAL));
            barsAlpha = t * t * (3 - 2 * t);
            rise = Math.round(5 * (1 - barsAlpha));
        } else if (data != null && data.isAwakened()) {
            barsAlpha = barsAlpha(minecraft, stats);
        }
        ChannelPreview preview = ChannelPreview.current();
        float pulse = 0.4F + 0.35F
            * (float) Math.sin((minecraft.ingameGUI.getUpdateCounter() + event.partialTicks) / 20F * Math.PI * 2);

        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        updateComposureFlash(stats.getComposure(), stats.getMaxComposure());
        int brainX = centre - BRAIN_ICON / 2, brainY = height - 36 - BRAIN_BOTTOM;
        if (HudSlots.COMPOSURE.begin(event.resolution, brainX, brainY, BRAIN_ICON, BRAIN_ICON)) {
            drawBrain(minecraft, brainX, brainY, stats.getComposure(), stats.getMaxComposure());
            HudSlots.COMPOSURE.end();
        }
        int barsWidth = BAR_WIDTH + 1 + ICON_SIZE, barsHeight = 2 * ROW_HEIGHT + ROW_GAP;
        boolean barsShown = barsAlpha > 0.01F;
        if ((barsShown || stats.isWatching())
            && HudSlots.BARS.begin(event.resolution, x, reserveRow, barsWidth, barsHeight)) {
            if (barsShown) {
                // Only show a draw when the current target and the caster's resources allow one.
                double reserveAfter = preview == null || !preview.draws() || preview.hunger ? stats.getReserve()
                    : stats.getReserve() - preview.draw.need();
                double staminaAfter = preview == null || !preview.draws() ? stats.getStamina()
                    : stats.getStamina() - preview.stamina;
                drawBars(
                    minecraft,
                    x,
                    reserveRow + rise,
                    staminaRow + rise,
                    new double[] { stats.getReserve(), reserveAfter, stats.getCapacity() },
                    new double[] { stats.getStamina(), staminaAfter, stats.getMaxStamina() },
                    pulse,
                    CastCue.fading(reserveFlashedAt),
                    barsAlpha);
            }
            if (stats.isWatching()) {
                int numbersX = x + BAR_WIDTH + ICON_SIZE + 3;
                if (barsShown) {
                    number(
                        minecraft,
                        HudSlots.BARS,
                        x,
                        numbersX,
                        reserveRow + rise,
                        "reserve",
                        stats.getReserve(),
                        stats.getCapacity());
                    number(
                        minecraft,
                        HudSlots.BARS,
                        x,
                        numbersX,
                        staminaRow + rise,
                        "stamina",
                        stats.getStamina(),
                        stats.getMaxStamina());
                }
                // Below stamina's, right of the food row; shown while the bars are faded too, as the brain is
                number(
                    minecraft,
                    HudSlots.BARS,
                    numbersX,
                    numbersX,
                    staminaRow + rise + ROW_HEIGHT + ROW_GAP,
                    "composure",
                    stats.getComposure(),
                    stats.getMaxComposure());
            }
            HudSlots.BARS.end();
        }
        // What the mage keeps standing, and what each costs a second
        if (barsAlpha > 0.01F && SustainedIndicator.any()
            && HudSlots.SUSTAINED.begin(
                event.resolution,
                x + 1,
                reserveRow - 10,
                SustainedIndicator.width(minecraft, SustainedIndicator.entries()),
                SustainedIndicator.HEIGHT)) {
            SustainedIndicator.draw(minecraft, x + 1, reserveRow + rise - 10, barsAlpha);
            HudSlots.SUSTAINED.end();
        }
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
        minecraft.getTextureManager()
            .bindTexture(Gui.icons);
    }

    /**
     * Both bars with their icons, each from what it holds, what a cast would leave and its most; the reserve
     * shaking red for as long as {@code refused} fades.
     */
    private void drawBars(Minecraft minecraft, int x, int reserveRow, int staminaRow, double[] reserve,
        double[] stamina, float pulse, float refused, float alpha) {
        int barInset = (ROW_HEIGHT - BAR_HEIGHT) / 2;
        minecraft.getTextureManager()
            .bindTexture(BARS);
        drawBar(x, reserveRow + barInset, RESERVE_U, reserve[0], reserve[1], reserve[2], pulse, reserve[1] < 0, alpha);
        if (refused > 0) {
            // The whole bar red for a moment, shaking: the reserve could not pay for the cast
            GL11.glColor4f(1, 0.25F, 0.2F, 0.85F * refused * alpha);
            drawSpan(x, reserveRow + barInset + random.nextInt(3) - 1, RESERVE_U, OVERLAY_V, 0, BAR_WIDTH);
            GL11.glColor4f(1, 1, 1, 1);
        }
        drawBar(x, staminaRow + barInset, STAMINA_U, stamina[0], stamina[1], stamina[2], pulse, stamina[1] < 0, alpha);
        GL11.glColor4f(1, 1, 1, alpha);
        minecraft.getTextureManager()
            .bindTexture(ICONS);
        func_146110_a(x + BAR_WIDTH + 1, reserveRow, 0, 0, ICON_SIZE, ICON_SIZE, 32, 16);
        func_146110_a(x + BAR_WIDTH + 1, staminaRow, ICON_SIZE, 0, ICON_SIZE, ICON_SIZE, 32, 16);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** Sample bars for Dashboard's editor: the reserve partly spent, stamina full. */
    static void drawBarsSample(int[] bounds, int screenWidth, int screenHeight) {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        INSTANCE.drawBars(
            Minecraft.getMinecraft(),
            bounds[0],
            bounds[1],
            bounds[1] + ROW_HEIGHT + ROW_GAP,
            new double[] { 0.7, 0.7, 1 },
            new double[] { 1, 1, 1 },
            0,
            0,
            1);
        GL11.glDisable(GL11.GL_BLEND);
    }

    /** A sample brain for Dashboard's editor, mostly full. */
    static void drawBrainSample(int[] bounds, int screenWidth, int screenHeight) {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        INSTANCE.drawBrain(Minecraft.getMinecraft(), bounds[0], bounds[1], 0.8, 1);
        GL11.glDisable(GL11.GL_BLEND);
    }

    /**
     * A bar filled to {@code value}, with the part a cast would take, down to {@code after}, pulsing; red when the
     * cast would take more than there is.
     */
    private void drawBar(int x, int y, int u, double value, double after, double max, float pulse, boolean overdrawn,
        float alpha) {
        GL11.glColor4f(1, 1, 1, alpha);
        drawSpan(x, y, u, UNDERLAY_V, 0, BAR_WIDTH);
        int full = filled(value, max), kept = filled(Math.max(0, after), max);
        if (kept > 0) drawSpan(x, y, u, OVERLAY_V, 0, kept);
        if (full > kept) {
            if (overdrawn) GL11.glColor4f(1, 0.35F, 0.3F, (pulse + 0.2F) * alpha);
            else GL11.glColor4f(1, 1, 1, pulse * alpha);
            drawSpan(x, y, u, OVERLAY_V, kept, full);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    /**
     * Columns {@code from} to {@code to} of a bar: its last few from the end of the texture's, the rest from its start.
     */
    private void drawSpan(int x, int y, int u, int v, int from, int to) {
        int split = BAR_WIDTH - BAR_END, end = u + BAR_TEXTURE_WIDTH - BAR_WIDTH;
        if (from < split) drawTexturedModalRect(x + from, y, u + from, v, Math.min(to, split) - from, BAR_HEIGHT);
        if (to > split) {
            int start = Math.max(from, split);
            drawTexturedModalRect(x + start, y, end + start, v, to - start, BAR_HEIGHT);
        }
    }

    /**
     * How visible the bars are: fully while a wand is held, and for a while after it is put away or either bar last
     * fell, then fading out. When the reserve fills up again, they show for a moment.
     */
    private float barsAlpha(Minecraft minecraft, MagicStats stats) {
        double linger = ClientConfig.magicBarsLingerSeconds;
        long now = Minecraft.getSystemTime();
        boolean fell = seenReserve >= 0 && stats.getReserve() < seenReserve - 0.01
            || seenStamina >= 0 && stats.getStamina() < seenStamina - 0.01;
        double full = stats.getCapacity() - 0.01;
        boolean fullAgain = seenReserve >= 0 && seenReserve < full && stats.getReserve() >= full;
        seenReserve = stats.getReserve();
        seenStamina = stats.getStamina();
        if (linger < 0) return 1;
        boolean refused = CastCue.fading(reserveFlashedAt) > 0;
        if (holdsWand(minecraft) || fell || refused || SustainedIndicator.any())
            barsUntil = now + (long) (linger * 1000);
        // A moment's sight of the full reserve, and a chime: the mage knows they are ready
        else if (fullAgain) {
            barsUntil = Math.max(barsUntil, now + FULL_AGAIN);
            chime(minecraft);
        }
        long past = now - barsUntil;
        float alpha = past <= 0 ? 1 : Math.max(0, 1 - (float) past / BARS_FADE);
        // Appearing, they fade in quickly rather than snap
        if (lastBarsAlpha <= 0.01F && alpha > 0.01F) barsShownAt = now;
        lastBarsAlpha = alpha;
        return alpha * Math.min(1, (float) (now - barsShownAt) / BARS_FADE_IN);
    }

    private static void chime(Minecraft minecraft) {
        for (int note = 0; note < CHIME_PITCHES.length; note++) minecraft.getSoundHandler()
            .playDelayedSound(PositionedSoundRecord.func_147674_a(CHIME, CHIME_PITCHES[note]), note * 2);
    }

    /** Flashes the reserve bar, showing it even if hidden: a cast was refused, the reserve too low to pay. */
    static void flashReserve() {
        reserveFlashedAt = Minecraft.getSystemTime();
    }

    private static boolean holdsWand(Minecraft minecraft) {
        for (CastingHand hand : CastingHand.values()) {
            ItemStack held = PlayerHandCompat.getItem(minecraft.thePlayer, hand);
            if (held != null && held.getItem() instanceof WandItem) return true;
        }
        return false;
    }

    /**
     * A row's numbers; the whole row, from its bar to the end of its numbers, takes the fill menu's right click, where
     * the row shows once its piece of the HUD is moved.
     */
    private void number(Minecraft minecraft, HudSlots.Slot slot, int rowX, int x, int rowY, String stat, double value,
        double max) {
        String text = String.format(java.util.Locale.ROOT, "%.0f/%.0f", value, max);
        minecraft.fontRenderer.drawStringWithShadow(text, x, rowY + 1, 0xE0E0E0);
        float[] at = slot.toScreen(rowX, rowY);
        int width = x + minecraft.fontRenderer.getStringWidth(text) - rowX;
        numbers.add(
            new Number(
                stat,
                value,
                Math.round(at[0]),
                Math.round(at[1]),
                Math.round(width * at[2]),
                Math.round(ROW_HEIGHT * at[2])));
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** With chat open, right-clicking a debug number offers to fill it. */
    @SubscribeEvent
    public void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        boolean rightDown = Mouse.isButtonDown(1), leftDown = Mouse.isButtonDown(0);
        boolean rightClick = rightDown && !rightWasDown, leftClick = leftDown && !leftWasDown;
        rightWasDown = rightDown;
        leftWasDown = leftDown;
        if (!(event.gui instanceof GuiChat)) {
            menu = null;
            return;
        }
        int mouseX = event.mouseX, mouseY = event.mouseY;
        if (rightClick) {
            menu = null;
            for (Number number : numbers)
                if (number.contains(mouseX, mouseY)) menu = new Menu(number.stat, mouseX, mouseY);
        }
        if (menu == null) {
            // A left click on a row fills in the command that sets it
            if (leftClick) for (Number number : numbers) if (number.contains(mouseX, mouseY)) {
                Minecraft.getMinecraft()
                    .displayGuiScreen(new GuiChat(MagicDebugOverlay.set(number.stat, number.value)));
                return;
            }
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        String fill = StatCollector.translateToLocal("uraltezauber.magic.fill");
        int width = minecraft.fontRenderer.getStringWidth(fill) + 8, height = 12;
        boolean over = mouseX >= menu.x && mouseX < menu.x + width && mouseY >= menu.y && mouseY < menu.y + height;
        if (leftClick) {
            if (over) minecraft.thePlayer.sendChatMessage("/uzmagic fill " + menu.stat);
            if (!rightClick) menu = null;
            return;
        }
        drawRect(menu.x, menu.y, menu.x + width, menu.y + height, 0xE0101018);
        drawRect(menu.x, menu.y, menu.x + width, menu.y + 1, 0xFF6060A0);
        minecraft.fontRenderer.drawStringWithShadow(fill, menu.x + 4, menu.y + 2, over ? 0xFFFF80 : 0xFFFFFF);
    }

    private static final class Number {

        private final String stat;
        private final double value;
        private final int x, y, width, height;

        private Number(String stat, double value, int x, int y, int width, int height) {
            this.stat = stat;
            this.value = value;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        private boolean contains(int mouseX, int mouseY) {
            return mouseX >= x - 1 && mouseX < x + width + 1 && mouseY >= y && mouseY < y + height;
        }
    }

    private static final class Menu {

        private final String stat;
        private final int x, y;

        private Menu(String stat, int x, int y) {
            this.stat = stat;
            this.x = x;
            this.y = y;
        }
    }

    /**
     * Composure as a brain, emptying from the top like a glass, the darkened brain showing where it has drained. It
     * shakes when composure drops, and trembles when little is left.
     */
    private void drawBrain(Minecraft minecraft, int x, int y, double composure, double max) {
        if (max <= 0) return;
        double share = clamp(composure, max) / max;
        boolean flashing = flashUntil > Minecraft.getSystemTime()
            && minecraft.ingameGUI.getUpdateCounter() / 3 % 2 == 1;
        random.setSeed(minecraft.ingameGUI.getUpdateCounter() * 312871L);
        if (flashing) y += brutalDrop ? random.nextInt(5) - 2 : random.nextInt(3) - 1;
        else if (share <= 0.2) y += random.nextInt(2);
        minecraft.getTextureManager()
            .bindTexture(BRAIN);
        GL11.glColor4f(1, 1, 1, 1);
        func_146110_a(x, y, BRAIN_ICON, 0, BRAIN_ICON, BRAIN_ICON, BRAIN_ICON * 2, BRAIN_ICON);
        int level = BRAIN_TOP + (int) Math.round((1 - share) * (BRAIN_BOTTOM - BRAIN_TOP));
        if (level < BRAIN_BOTTOM)
            func_146110_a(x, y + level, 0, level, BRAIN_ICON, BRAIN_BOTTOM - level, BRAIN_ICON * 2, BRAIN_ICON);
    }

    private void updateComposureFlash(double composure, double max) {
        double current = max <= 0 ? 0 : clamp(composure, max);
        if (lastComposure < 0) {
            lastComposure = previousComposure = current;
            return;
        }
        double drop = lastComposure - current;
        if (drop > 0) {
            previousComposure = lastComposure;
            // A tenth of the whole at once is a brutal drop
            brutalDrop = drop > max / 10;
            flashUntil = Minecraft.getSystemTime() + (brutalDrop ? BRUTAL_DROP_FLASH : SLOW_DROP_FLASH);
        } else if (current > lastComposure || flashUntil <= Minecraft.getSystemTime()) {
            previousComposure = current;
            brutalDrop = false;
            if (current > lastComposure) flashUntil = 0;
        }
        lastComposure = current;
    }

    private static int filled(double value, double max) {
        if (max <= 0 || value <= 0) return 0;
        return (int) Math.ceil(Math.min(1, value / max) * BAR_WIDTH);
    }

    private static double clamp(double value, double max) {
        return Math.max(0, Math.min(max, value));
    }

    /**
     * The heart beats below 40% of stamina, flashing the red edge, and is heard below a quarter, beating faster and
     * louder the closer it comes to nothing.
     */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        tickAwakening(minecraft);
        MagicStats stats = minecraft.thePlayer == null || minecraft.isGamePaused() ? null
            : MagicStats.get(minecraft.thePlayer);
        if (pulse > 0) pulse--;
        if (stats == null || stats.getMaxStamina() <= 0 || !minecraft.thePlayer.isEntityAlive()) {
            beatCountdown = outCountdown = 0;
            return;
        }
        double share = stats.getStamina() / stats.getMaxStamina();
        // Health starting to pay is felt as one hard beat at once
        if (lastStamina > 0 && stats.getStamina() <= 0) beatCountdown = 1;
        lastStamina = stats.getStamina();
        // The edge flashes on every beat while it shows; the heart is only heard the closer it gets to nothing
        float tired = (float) Math.max(0, Math.min(1, 1 - share / RED_BELOW)),
            urgency = (float) Math.max(0, Math.min(1, 1 - share / HEARTBEAT_BELOW));
        if (outCountdown > 0 && --outCountdown == 0) play(minecraft, HEARTBEAT_OUT, 0.35F + 0.5F * urgency);
        if (share >= RED_BELOW && beatCountdown <= 1) {
            beatCountdown = 0;
            return;
        }
        if (beatCountdown > 0 && --beatCountdown > 0) return;
        if (share < HEARTBEAT_BELOW) {
            play(minecraft, HEARTBEAT_IN, 0.45F + 0.55F * urgency);
            outCountdown = 5;
        }
        pulse = PULSE_TICKS;
        pulsePeak = 0.35F + 0.5F * tired;
        beatCountdown = Math.round(34 - 20 * tired);
    }

    private static void play(Minecraft minecraft, ResourceLocation sound, float volume) {
        minecraft.getSoundHandler()
            .playSound(new InnerSound(sound, volume, 1));
    }

    /** A sound heard from within, at a set volume, wherever the player stands. */
    private static final class InnerSound extends PositionedSound {

        private InnerSound(ResourceLocation sound, float volume, float pitch) {
            super(sound);
            this.volume = volume;
            field_147663_c = pitch;
            field_147666_i = ISound.AttenuationType.NONE;
        }
    }

    /** Luxbound draws its own bars where these would go; these then sit above them. */
    private static final class Luxbound {

        private static final boolean PRESENT = cpw.mods.fml.common.Loader.isModLoaded("luxbound");
    }
}
