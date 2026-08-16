package org.fentanylsolutions.uraltezauber.client.render;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector4f;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws the near end of local-player lightning after the wand so Minecraft's hand pass cannot hide its origin. */
@SideOnly(Side.CLIENT)
public final class FirstPersonLightningRootEffects {

    private static final int ROOT_LIFETIME_TICKS = 4;
    private static final double ROOT_SCREEN_HEIGHT_FRACTION = 0.04;
    private static final double PROBE_DISTANCE = 1.0 / 64;
    private static final double MAX_LOCAL_ROOT_LENGTH = 0.5;
    private static final double PATH_JITTER = 0.028;
    private static final int PATH_POINT_COUNT = 7;
    private static final double ROOT_HALO_HALF_WIDTH = RenderLightningArc.BASE_HALF_WIDTH * 0.35;
    private static final double ROOT_CORE_HALF_WIDTH = RenderLightningArc.BASE_HALF_WIDTH * 0.12;

    private static ResourceLocation trackedSpell;
    private static CastingHand trackedHand;
    private static int expiresAtTick = Integer.MIN_VALUE;
    private static int lastDiagnosticTick = Integer.MIN_VALUE;

    public static void track(EntityLivingBase caster, ResourceLocation spellId) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (caster == null || caster != minecraft.thePlayer || spellId == null) {
            return;
        }
        trackedSpell = spellId;
        trackedHand = PlayerHandCompat.getActiveHand(minecraft.thePlayer);
        expiresAtTick = minecraft.thePlayer.ticksExisted + ROOT_LIFETIME_TICKS;
    }

    static boolean isActive(EntityLivingBase holder, CastingHand hand) {
        Minecraft minecraft = Minecraft.getMinecraft();
        return holder != null && holder == minecraft.thePlayer
            && hand != null
            && hand == trackedHand
            && trackedSpell != null
            && minecraft.thePlayer.ticksExisted <= expiresAtTick;
    }

    public static void renderAfterWand(EntityLivingBase holder, ItemStack renderedStack, int pass,
        ItemRenderType type) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (holder == null || holder != minecraft.thePlayer
            || minecraft.gameSettings.thirdPersonView != 0
            || type != ItemRenderType.EQUIPPED_FIRST_PERSON
            || pass != 0
            || renderedStack == null
            || trackedSpell == null
            || minecraft.thePlayer.ticksExisted > expiresAtTick) {
            return;
        }
        CastingHand renderedHand = WandCastingAnimations.renderedHand(minecraft.thePlayer, renderedStack);
        if (renderedHand == null || renderedHand != trackedHand || !stillSelected(renderedStack, trackedSpell)) {
            return;
        }

        Vec3 localTip = LightningWandTipPolicy.localTip();
        Vec3 tipScreen = WandCastingDiagnostics.currentItemPositionToScreen(localTip);
        Vec3 xProbe = WandCastingDiagnostics.currentItemPositionToScreen(localTip.addVector(PROBE_DISTANCE, 0, 0));
        Vec3 yProbe = WandCastingDiagnostics.currentItemPositionToScreen(localTip.addVector(0, PROBE_DISTANCE, 0));
        if (tipScreen == null || xProbe == null || yProbe == null) {
            return;
        }

        double towardCenterX = minecraft.displayWidth * 0.5 - tipScreen.xCoord;
        double towardCenterY = minecraft.displayHeight * 0.5 - tipScreen.yCoord;
        double screenDistance = Math.sqrt(towardCenterX * towardCenterX + towardCenterY * towardCenterY);
        if (screenDistance < 1) {
            return;
        }
        double rootLength = Math.min(minecraft.displayHeight * ROOT_SCREEN_HEIGHT_FRACTION, screenDistance);
        Vec3 localAdjustment = LightningWandTipCad.solveScreenAdjustment(
            tipScreen,
            xProbe,
            yProbe,
            towardCenterX / screenDistance * rootLength,
            towardCenterY / screenDistance * rootLength,
            MAX_LOCAL_ROOT_LENGTH);
        if (localAdjustment == null || localAdjustment.lengthVector() < 1.0E-6) {
            return;
        }

        Matrix4f itemMatrix = currentModelView();
        List<Vec3> eyePath = toEyePath(
            createLocalPath(localTip, localAdjustment, Minecraft.getSystemTime() * 0.018 + trackedSpell.hashCode()),
            itemMatrix);
        if (eyePath.size() >= 2) {
            recordDiagnostics(eyePath);
            draw(eyePath);
        }
    }

    static List<Vec3> createLocalPath(Vec3 start, Vec3 adjustment, double phase) {
        List<Vec3> points = new ArrayList<>(PATH_POINT_COUNT);
        double planarLength = Math.sqrt(adjustment.xCoord * adjustment.xCoord + adjustment.yCoord * adjustment.yCoord);
        double perpendicularX = planarLength < 1.0E-8 ? 0 : -adjustment.yCoord / planarLength;
        double perpendicularY = planarLength < 1.0E-8 ? 0 : adjustment.xCoord / planarLength;
        for (int index = 0; index < PATH_POINT_COUNT; index++) {
            double progress = (double) index / (PATH_POINT_COUNT - 1);
            double envelope = Math.sin(progress * Math.PI);
            double jitterWave = Math.sin(phase + progress * Math.PI * 4.6)
                + 0.38 * Math.sin(phase * 1.73 - progress * Math.PI * 7.2);
            double jitter = jitterWave * planarLength * PATH_JITTER * envelope;
            points.add(
                start.addVector(
                    adjustment.xCoord * progress + perpendicularX * jitter,
                    adjustment.yCoord * progress + perpendicularY * jitter,
                    adjustment.zCoord * progress));
        }
        return points;
    }

    private static List<Vec3> toEyePath(List<Vec3> localPath, Matrix4f itemMatrix) {
        List<Vec3> eyePath = new ArrayList<>(localPath.size());
        for (Vec3 point : localPath) {
            Vector4f eye = Matrix4f.transform(
                itemMatrix,
                new Vector4f((float) point.xCoord, (float) point.yCoord, (float) point.zCoord, 1),
                null);
            if (Math.abs(eye.w) < 1.0E-6F) {
                return Collections.emptyList();
            }
            double inverseW = 1 / eye.w;
            eyePath.add(Vec3.createVectorHelper(eye.x * inverseW, eye.y * inverseW, eye.z * inverseW));
        }
        return eyePath;
    }

    private static void recordDiagnostics(List<Vec3> eyePath) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!UralteZauber.isDebugMode() || minecraft.thePlayer == null
            || !ShaderPackCompatibility.isShaderPackActive()) {
            return;
        }
        int tick = minecraft.thePlayer.ticksExisted;
        if (lastDiagnosticTick != Integer.MIN_VALUE && tick - lastDiagnosticTick < 20) {
            return;
        }
        lastDiagnosticTick = tick;
        String packName = ShaderPackCompatibility.currentShaderPackName();
        UralteZauber.debug(
            "[LIGHTNING_ROOT_RENDER] pack={} points={} eyeDepth={}..{}",
            packName == null ? "shaders off" : packName,
            eyePath.size(),
            String.format(java.util.Locale.ROOT, "%.3f", -eyePath.get(0).zCoord),
            String.format(java.util.Locale.ROOT, "%.3f", -eyePath.get(eyePath.size() - 1).zCoord));
    }

    private static void draw(List<Vec3> eyePath) {
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glLoadIdentity();
            RenderLightningArc.bindNeutralTexture();
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            drawTaperedRibbon(eyePath, ROOT_HALO_HALF_WIDTH, 0.35F, 0.75F, 1, 0.42F);
            drawTaperedRibbon(eyePath, ROOT_CORE_HALF_WIDTH, 1, 1, 1, 0.9F);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static void drawTaperedRibbon(List<Vec3> points, double halfWidth, float red, float green, float blue,
        float alpha) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL11.GL_QUAD_STRIP);
        tessellator.setBrightness(0xF000F0);
        for (int index = 0; index < points.size(); index++) {
            Vec3 previous = points.get(Math.max(0, index - 1));
            Vec3 next = points.get(Math.min(points.size() - 1, index + 1));
            double tangentX = next.xCoord - previous.xCoord;
            double tangentY = next.yCoord - previous.yCoord;
            double tangentLength = Math.sqrt(tangentX * tangentX + tangentY * tangentY);
            if (tangentLength < 1.0E-8) {
                tangentX = 1;
                tangentY = 0;
                tangentLength = 1;
            }

            Vec3 point = points.get(index);
            double progress = (double) index / (points.size() - 1);
            double smoothProgress = progress * progress * (3 - 2 * progress);
            double sideX = -tangentY / tangentLength * halfWidth;
            double sideY = tangentX / tangentLength * halfWidth;
            tessellator.setColorRGBA_F(red, green, blue, alpha * (float) (1 - smoothProgress));
            tessellator.addVertexWithUV(point.xCoord + sideX, point.yCoord + sideY, point.zCoord, progress, 0);
            tessellator.addVertexWithUV(point.xCoord - sideX, point.yCoord - sideY, point.zCoord, progress, 1);
        }
        tessellator.draw();
    }

    private static boolean stillSelected(ItemStack stack, ResourceLocation spellId) {
        if (!(stack.getItem() instanceof WandItem wand)) {
            return false;
        }
        int slotCount = wand.getSpellSlotCount(stack);
        return slotCount > 0 && spellId.equals(WandData.getSelectedSpell(stack, slotCount));
    }

    private static Matrix4f currentModelView() {
        FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, buffer);
        buffer.rewind();
        Matrix4f matrix = new Matrix4f();
        matrix.load(buffer);
        return matrix;
    }

    private FirstPersonLightningRootEffects() {}
}
