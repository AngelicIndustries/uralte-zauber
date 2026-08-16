package org.fentanylsolutions.uraltezauber.client.render;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.lwjgl.input.Keyboard;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** In-game first-person CAD controls for calibrating the lightning origin against a rendered wand. */
@SideOnly(Side.CLIENT)
public final class LightningWandTipCad {

    public static final LightningWandTipCad INSTANCE = new LightningWandTipCad();

    private static final double PROBE_DISTANCE = 1.0 / 64;
    private static final double DEFAULT_LOCAL_STEP = 1.0 / 64;
    private static final double FINE_LOCAL_STEP = 1.0 / 256;
    private static final double MAX_LOCAL_NUDGE = 0.125;
    private static final double MIN_DETERMINANT = 1.0E-5;

    private static boolean enabled;
    private static Vec3 markerScreen;
    private static Vec3 xProbeScreen;
    private static Vec3 yProbeScreen;
    private static int markerTick = Integer.MIN_VALUE;
    private static ResourceLocation markerSpell;

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean setEnabled(boolean value) {
        enabled = value;
        if (!enabled) {
            clearMarker();
        }
        return enabled;
    }

    public static boolean toggle() {
        return setEnabled(!enabled);
    }

    static void captureItemProjection(EntityPlayer player, ItemRenderType type, CastingHand hand,
        ResourceLocation spellId, Vec3 localTip) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!enabled || player == null
            || player != minecraft.thePlayer
            || hand == null
            || localTip == null
            || minecraft.gameSettings.thirdPersonView != 0
            || type != ItemRenderType.EQUIPPED_FIRST_PERSON) {
            return;
        }
        Vec3 tipScreen = WandCastingDiagnostics.currentItemPositionToScreen(localTip);
        Vec3 xScreen = WandCastingDiagnostics.currentItemPositionToScreen(localTip.addVector(PROBE_DISTANCE, 0, 0));
        Vec3 yScreen = WandCastingDiagnostics.currentItemPositionToScreen(localTip.addVector(0, PROBE_DISTANCE, 0));
        if (!finite(tipScreen) || !finite(xScreen) || !finite(yScreen)) {
            return;
        }
        markerScreen = tipScreen;
        xProbeScreen = xScreen;
        yProbeScreen = yScreen;
        markerTick = player.ticksExisted;
        markerSpell = spellId;
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!enabled || !Keyboard.getEventKeyState()
            || minecraft.currentScreen != null
            || !minecraft.inGameHasFocus
            || minecraft.thePlayer == null) {
            return;
        }
        boolean fine = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        int screenStep = fine ? 2 : 8;
        switch (Keyboard.getEventKey()) {
            case Keyboard.KEY_LEFT -> nudgeScreen(minecraft, -screenStep, 0, fine);
            case Keyboard.KEY_RIGHT -> nudgeScreen(minecraft, screenStep, 0, fine);
            case Keyboard.KEY_UP -> nudgeScreen(minecraft, 0, -screenStep, fine);
            case Keyboard.KEY_DOWN -> nudgeScreen(minecraft, 0, screenStep, fine);
            case Keyboard.KEY_PRIOR -> LightningWandTipTuning.add(0, 0, fine ? FINE_LOCAL_STEP : DEFAULT_LOCAL_STEP);
            case Keyboard.KEY_NEXT -> LightningWandTipTuning.add(0, 0, fine ? -FINE_LOCAL_STEP : -DEFAULT_LOCAL_STEP);
            case Keyboard.KEY_HOME -> LightningWandTipTuning.reset();
            default -> {
                return;
            }
        }
        markerTick = Integer.MIN_VALUE;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void render(RenderGameOverlayEvent.Post event) {
        if (!enabled || event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        String status;
        if (player == null) {
            status = "join a world";
        } else if (minecraft.gameSettings.thirdPersonView != 0) {
            status = "switch to first person";
        } else if (!hasCurrentMarker(player)) {
            status = "hold a wand with Lightning Ray or Chain Lightning selected";
        } else {
            drawMarker(minecraft, event, markerScreen);
            status = player.getItemInUse() == null ? markerSpell.toString() : "release use for free marker movement";
        }
        drawCentered(
            minecraft,
            event,
            8,
            String.format(Locale.ROOT, "Lightning Tip CAD | %s | %s", LightningWandTipTuning.describe(), status),
            0xFFFFFF);
        drawCentered(minecraft, event, 20, RenderLightningArc.diagnosticSummary(), 0xFFD080);
        drawCentered(
            minecraft,
            event,
            32,
            "Arrows: move lightning origin | Shift: fine | PgUp/PgDn: depth | Home: reset | autosaved",
            0x80FFFF);
    }

    private static void nudgeScreen(Minecraft minecraft, int screenX, int screenY, boolean fine) {
        Vec3 adjustment = hasCurrentMarker(minecraft.thePlayer)
            ? solveScreenAdjustment(markerScreen, xProbeScreen, yProbeScreen, screenX, screenY)
            : null;
        if (adjustment == null) {
            double step = fine ? FINE_LOCAL_STEP : DEFAULT_LOCAL_STEP;
            LightningWandTipTuning.add(Math.signum(screenX) * step, -Math.signum(screenY) * step, 0);
            return;
        }
        LightningWandTipTuning.add(adjustment.xCoord, adjustment.yCoord, 0);
    }

    static Vec3 solveScreenAdjustment(Vec3 origin, Vec3 xProbe, Vec3 yProbe, double screenX, double screenY) {
        return solveScreenAdjustment(origin, xProbe, yProbe, screenX, screenY, MAX_LOCAL_NUDGE);
    }

    static Vec3 solveScreenAdjustment(Vec3 origin, Vec3 xProbe, Vec3 yProbe, double screenX, double screenY,
        double maxLocalNudge) {
        if (!finite(origin) || !finite(xProbe) || !finite(yProbe)) {
            return null;
        }
        double xAxisX = (xProbe.xCoord - origin.xCoord) / PROBE_DISTANCE;
        double xAxisY = (xProbe.yCoord - origin.yCoord) / PROBE_DISTANCE;
        double yAxisX = (yProbe.xCoord - origin.xCoord) / PROBE_DISTANCE;
        double yAxisY = (yProbe.yCoord - origin.yCoord) / PROBE_DISTANCE;
        double determinant = xAxisX * yAxisY - xAxisY * yAxisX;
        if (!Double.isFinite(determinant) || Math.abs(determinant) < MIN_DETERMINANT) {
            return null;
        }
        double localX = (screenX * yAxisY - screenY * yAxisX) / determinant;
        double localY = (xAxisX * screenY - xAxisY * screenX) / determinant;
        double magnitude = Math.sqrt(localX * localX + localY * localY);
        if (!Double.isFinite(magnitude)) {
            return null;
        }
        if (!Double.isFinite(maxLocalNudge) || maxLocalNudge <= 0) {
            return null;
        }
        if (magnitude > maxLocalNudge) {
            double scale = maxLocalNudge / magnitude;
            localX *= scale;
            localY *= scale;
        }
        return Vec3.createVectorHelper(localX, localY, 0);
    }

    private static boolean hasCurrentMarker(EntityPlayer player) {
        return player != null && markerScreen != null && player.ticksExisted - markerTick <= 2;
    }

    private static void drawMarker(Minecraft minecraft, RenderGameOverlayEvent.Post event, Vec3 physicalScreen) {
        double scaleX = (double) event.resolution.getScaledWidth() / minecraft.displayWidth;
        double scaleY = (double) event.resolution.getScaledHeight() / minecraft.displayHeight;
        int x = (int) Math.round(physicalScreen.xCoord * scaleX);
        int y = (int) Math.round(physicalScreen.yCoord * scaleY);
        int black = 0xE0000000;
        int cyan = 0xFF40FFFF;
        Gui.drawRect(x - 8, y - 2, x + 9, y + 3, black);
        Gui.drawRect(x - 2, y - 8, x + 3, y + 9, black);
        Gui.drawRect(x - 7, y - 1, x + 8, y + 2, cyan);
        Gui.drawRect(x - 1, y - 7, x + 2, y + 8, cyan);
        Gui.drawRect(x, y, x + 1, y + 1, 0xFFFF40FF);
    }

    private static void drawCentered(Minecraft minecraft, RenderGameOverlayEvent.Post event, int y, String text,
        int color) {
        int x = (event.resolution.getScaledWidth() - minecraft.fontRenderer.getStringWidth(text)) / 2;
        minecraft.fontRenderer.drawStringWithShadow(text, x, y, color);
    }

    private static boolean finite(Vec3 vector) {
        return vector != null && Double.isFinite(vector.xCoord)
            && Double.isFinite(vector.yCoord)
            && Double.isFinite(vector.zCoord);
    }

    private static void clearMarker() {
        markerScreen = null;
        xProbeScreen = null;
        yProbeScreen = null;
        markerTick = Integer.MIN_VALUE;
        markerSpell = null;
    }

    private LightningWandTipCad() {}
}
