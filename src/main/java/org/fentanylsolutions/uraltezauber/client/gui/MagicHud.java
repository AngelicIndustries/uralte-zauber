package org.fentanylsolutions.uraltezauber.client.gui;

import java.util.Random;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The reserve and stamina bars, each with its icon, and the composure brains above the hunger row (above
 * Luxbound's, when it is there). While a channelled spell is shown, the bars pulse over what casting it would take.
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
    private static final int ICON_SPACING = 8, BAR_WIDTH = 90, BAR_HEIGHT = 5, ROW_GAP = 1, ROW_HEIGHT = 9,
        ICON_SIZE = 9;
    private static final int RESERVE_U = 0, STAMINA_U = 90, UNDERLAY_V = 9, OVERLAY_V = 14;
    private static final int BRAINS = 10, BRAIN_SIZE = 9, BRAIN_BACKGROUND_U = 0, BRAIN_V = 28, BRAIN_STATE_U = 36,
        BRAIN_STATES = 8;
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

    @SubscribeEvent
    public void onRenderBars(RenderGameOverlayEvent.Post event) {
        if (event.type != ElementType.AIR) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        numbers.clear();
        if (minecraft.thePlayer == null || minecraft.thePlayer.ridingEntity != null
            || !minecraft.playerController.shouldDrawHUD()) return;
        MagicStats stats = MagicStats.get(minecraft.thePlayer);
        if (stats == null) return;
        int x = event.resolution.getScaledWidth() / 2 + 91 - BAR_WIDTH;
        int brainsY = event.resolution.getScaledHeight() - 49;
        if (minecraft.thePlayer.isInsideOfMaterial(Material.water)) brainsY -= 10;
        if (Luxbound.PRESENT) brainsY -= 2 * (BAR_HEIGHT + ROW_GAP) + BRAIN_SIZE + ROW_GAP;
        int staminaRow = brainsY - ROW_HEIGHT - ROW_GAP, reserveRow = staminaRow - ROW_HEIGHT - ROW_GAP;
        int barInset = (ROW_HEIGHT - BAR_HEIGHT) / 2;
        ChannelPreview preview = ChannelPreview.current();
        float pulse = 0.4F + 0.35F
            * (float) Math.sin((minecraft.ingameGUI.getUpdateCounter() + event.partialTicks) / 20F * Math.PI * 2);

        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        minecraft.getTextureManager()
            .bindTexture(BARS);
        updateComposureFlash(stats.getComposure(), stats.getMaxComposure());
        drawBrains(minecraft, x, brainsY, stats.getComposure(), stats.getMaxComposure());
        // What the cast needs, even past the reserve: then the whole bar flashes red, and the cast does not go off
        double reserveAfter = preview == null ? stats.getReserve() : stats.getReserve() - preview.draw.need();
        drawBar(
            x,
            reserveRow + barInset,
            RESERVE_U,
            stats.getReserve(),
            reserveAfter,
            stats.getCapacity(),
            pulse,
            reserveAfter < 0);
        double staminaAfter = preview == null ? stats.getStamina() : stats.getStamina() - preview.stamina;
        drawBar(
            x,
            staminaRow + barInset,
            STAMINA_U,
            stats.getStamina(),
            staminaAfter,
            stats.getMaxStamina(),
            pulse,
            staminaAfter < 0);
        GL11.glColor4f(1, 1, 1, 1);
        minecraft.getTextureManager()
            .bindTexture(ICONS);
        func_146110_a(x + BAR_WIDTH + 1, reserveRow, 0, 0, ICON_SIZE, ICON_SIZE, 32, 16);
        func_146110_a(x + BAR_WIDTH + 1, staminaRow, ICON_SIZE, 0, ICON_SIZE, ICON_SIZE, 32, 16);
        if (stats.isWatching()) {
            int numbersX = x + BAR_WIDTH + ICON_SIZE + 3;
            number(minecraft, x, numbersX, reserveRow, "reserve", stats.getReserve(), stats.getCapacity());
            number(minecraft, x, numbersX, staminaRow, "stamina", stats.getStamina(), stats.getMaxStamina());
            number(minecraft, x, numbersX, brainsY, "composure", stats.getComposure(), stats.getMaxComposure());
        }
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
        minecraft.getTextureManager()
            .bindTexture(Gui.icons);
    }

    /**
     * A bar filled to {@code value}, with the part a cast would take, down to {@code after}, pulsing; red when the
     * cast would take more than there is.
     */
    private void drawBar(int x, int y, int u, double value, double after, double max, float pulse, boolean overdrawn) {
        drawTexturedModalRect(x, y, u, UNDERLAY_V, BAR_WIDTH, BAR_HEIGHT);
        int full = filled(value, max), kept = filled(Math.max(0, after), max);
        if (kept > 0) drawTexturedModalRect(x, y, u, OVERLAY_V, kept, BAR_HEIGHT);
        if (full > kept) {
            if (overdrawn) GL11.glColor4f(1, 0.35F, 0.3F, pulse + 0.2F);
            else GL11.glColor4f(1, 1, 1, pulse);
            drawTexturedModalRect(x + kept, y, u + kept, OVERLAY_V, full - kept, BAR_HEIGHT);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    /** A row's numbers; the whole row, from its bar to the end of its numbers, takes the fill menu's right click. */
    private void number(Minecraft minecraft, int rowX, int x, int rowY, String stat, double value, double max) {
        String text = String.format(java.util.Locale.ROOT, "%.0f/%.0f", value, max);
        minecraft.fontRenderer.drawStringWithShadow(text, x, rowY + 1, 0xE0E0E0);
        numbers.add(
            new Number(stat, value, rowX, rowY, x + minecraft.fontRenderer.getStringWidth(text) - rowX, ROW_HEIGHT));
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

    private void drawBrains(Minecraft minecraft, int x, int y, double composure, double max) {
        if (max <= 0) return;
        double current = clamp(composure, max), previous = clamp(previousComposure, max);
        boolean flashing = flashUntil > Minecraft.getSystemTime()
            && minecraft.ingameGUI.getUpdateCounter() / 3 % 2 == 1;
        random.setSeed(minecraft.ingameGUI.getUpdateCounter() * 312871L);
        for (int i = 0; i < BRAINS; i++) {
            int iconX = x + BAR_WIDTH - BRAIN_SIZE - i * ICON_SPACING, iconY = y;
            if (current <= max * 0.2) iconY += random.nextInt(2);
            boolean hit = flashing && brainState(i, current, max) != brainState(i, previous, max);
            if (hit) iconY += brutalDrop ? random.nextInt(5) - 2 : random.nextInt(3) - 1;
            int backgroundU = BRAIN_BACKGROUND_U + (hit ? brutalDrop ? BRAIN_SIZE * 2 : BRAIN_SIZE : 0);
            drawTexturedModalRect(iconX, iconY, backgroundU, BRAIN_V, BRAIN_SIZE, BRAIN_SIZE);
            if (flashing) drawBrainState(iconX, iconY, brainState(i, previous, max));
            drawBrainState(iconX, iconY, brainState(i, current, max));
        }
    }

    private void drawBrainState(int x, int y, int state) {
        if (state >= 0)
            drawTexturedModalRect(x, y, BRAIN_STATE_U + state * BRAIN_SIZE, BRAIN_V, BRAIN_SIZE, BRAIN_SIZE);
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
            brutalDrop = drop > max / BRAINS;
            flashUntil = Minecraft.getSystemTime() + (brutalDrop ? BRUTAL_DROP_FLASH : SLOW_DROP_FLASH);
        } else if (current > lastComposure || flashUntil <= Minecraft.getSystemTime()) {
            previousComposure = current;
            brutalDrop = false;
            if (current > lastComposure) flashUntil = 0;
        }
        lastComposure = current;
    }

    private static int brainState(int index, double composure, double max) {
        double perBrain = max / BRAINS, local = composure - index * perBrain;
        if (perBrain <= 0 || local <= 0) return -1;
        double fill = Math.min(1, local / perBrain);
        return Math.min(BRAIN_STATES - 1, (int) Math.floor((1 - fill) * BRAIN_STATES));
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
            .playSound(new Heartbeat(sound, volume));
    }

    /** A sound heard from within, at a set volume, wherever the player stands. */
    private static final class Heartbeat extends PositionedSound {

        private Heartbeat(ResourceLocation sound, float volume) {
            super(sound);
            this.volume = volume;
            field_147663_c = 1;
            field_147666_i = ISound.AttenuationType.NONE;
        }
    }

    /** Luxbound draws its own bars where these would go; these then sit above them. */
    private static final class Luxbound {

        private static final boolean PRESENT = cpw.mods.fml.common.Loader.isModLoaded("luxbound");
    }
}
