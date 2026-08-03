package org.fentanylsolutions.uraltezauber.client.render;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector4f;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Debug-only correlation between the actual rendered wand and ray geometry. */
@SideOnly(Side.CLIENT)
public final class WandCastingDiagnostics {

    private static final WandCastingDiagnostics INSTANCE = new WandCastingDiagnostics();
    private static final int VIEW_COUNT = 3;
    private static final int LOG_INTERVAL_TICKS = 10;
    private static final float ICON_DEPTH_CENTER = -0.03125F;
    private static final Vector4f ICON_HANDLE = new Vector4f(0.88F, 0.12F, ICON_DEPTH_CENTER, 1);
    private static final Vector4f ICON_CENTER = new Vector4f(0.5F, 0.5F, ICON_DEPTH_CENTER, 1);
    private static final Vector4f ICON_TIP = new Vector4f(0.12F, 0.88F, ICON_DEPTH_CENTER, 1);

    private static final long[] lastRenderLogTick = { Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE };
    private static final int[] lastRenderUseDuration = { -1, -1, -1 };
    private static final long[] lastRayLogTick = { Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE };
    private static final Vec3[] lastRenderedTip = new Vec3[VIEW_COUNT];
    private static final int[] lastRenderedTipTick = { Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE };
    private static final ResourceLocation[] lastRenderedSpell = new ResourceLocation[VIEW_COUNT];

    private static Matrix4f worldView;
    private static Matrix4f inverseWorldView;
    private static Vec3 cameraPosition;
    private static int matrixView = -1;
    private static int matrixTick = Integer.MIN_VALUE;
    private static float lastPartialTicks;
    private static Vec3 lastRayOrigin;
    private static Vec3 lastRayEnd;
    private static ResourceLocation lastRaySpell;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void captureFirstPersonWorldView(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        lastPartialTicks = event.partialTicks;
        if (capturesWandMatrices() && minecraft.thePlayer != null && minecraft.gameSettings.thirdPersonView == 0) {
            captureWorldView(minecraft.thePlayer, event.partialTicks, 0);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void captureThirdPersonWorldView(RenderLivingEvent.Pre event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (capturesWandMatrices() && minecraft.thePlayer != null
            && event.entity == minecraft.thePlayer
            && minecraft.gameSettings.thirdPersonView != 0) {
            captureWorldView(minecraft.thePlayer, lastPartialTicks, minecraft.gameSettings.thirdPersonView);
        }
    }

    public static void logRenderedWand(EntityPlayer player, ItemRenderType type, CastingHand hand,
        ResourceLocation spellId) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (player == null || player != minecraft.thePlayer || !SpellCasting.isContinuousRaySpell(spellId)) {
            return;
        }
        int view = minecraft.gameSettings.thirdPersonView;
        if (view < 0 || view >= VIEW_COUNT
            || view == 0 && type != ItemRenderType.EQUIPPED_FIRST_PERSON
            || view != 0 && type != ItemRenderType.EQUIPPED) {
            return;
        }

        Matrix4f renderedMatrix = currentModelView();
        Vec3 handle = renderedWorldPosition(renderedMatrix, ICON_HANDLE, view);
        Vec3 center = renderedWorldPosition(renderedMatrix, ICON_CENTER, view);
        Vec3 tip = renderedWorldPosition(renderedMatrix, ICON_TIP, view);
        lastRenderedTip[view] = tip;
        lastRenderedTipTick[view] = player.ticksExisted;
        lastRenderedSpell[view] = spellId;
        if (!UralteZauber.isDebugMode()) {
            return;
        }

        int useDuration = player.getItemInUseDuration();
        long tick = player.ticksExisted;
        boolean newCast = lastRenderUseDuration[view] < 0 || useDuration < lastRenderUseDuration[view];
        if (!newCast && tick - lastRenderLogTick[view] < LOG_INTERVAL_TICKS) {
            return;
        }
        lastRenderUseDuration[view] = useDuration;
        lastRenderLogTick[view] = tick;

        Vec3 eye = eye(player);
        Vec3 look = player.getLookVec();
        Vec3 computedRayOrigin = view == 0 ? WandCastingAnimations.firstPersonRayOrigin(player, hand)
            : RayCasting.visualOrigin(player);

        UralteZauber.debug(
            "[WAND_RAY_RENDER] view={} renderType={} tick={} useTicks={} spell={} hand={} "
                + "player={} eye={} camera={} look={} handle={} center={} tip={} handleToTip={} "
                + "computedRayOrigin={} computedRayOriginMinusTip={} latestRaySpell={} latestRayOrigin={} "
                + "latestRayEnd={} latestRayOriginMinusTip={} "
                + "matrixView={} matrixTick={}",
            viewName(view),
            type,
            tick,
            useDuration,
            spellId,
            hand,
            vector(player.posX, player.posY, player.posZ),
            vector(eye),
            vector(cameraPosition),
            vector(look),
            vector(handle),
            vector(center),
            vector(tip),
            vector(difference(tip, handle)),
            vector(computedRayOrigin),
            vector(difference(computedRayOrigin, tip)),
            lastRaySpell,
            vector(lastRayOrigin),
            vector(lastRayEnd),
            vector(difference(lastRayOrigin, tip)),
            matrixView < 0 ? "NONE" : viewName(matrixView),
            matrixTick);
    }

    public static void logRayEffect(ResourceLocation spellId, Vec3 origin, Vec3 direction, double distance,
        int targetEntityId) {
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (!UralteZauber.isDebugMode() || player == null || !SpellCasting.isContinuousRaySpell(spellId)) {
            return;
        }
        Vec3 end = origin
            .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
        lastRaySpell = spellId;
        lastRayOrigin = copy(origin);
        lastRayEnd = copy(end);

        int view = minecraft.gameSettings.thirdPersonView;
        if (view < 0 || view >= VIEW_COUNT) {
            return;
        }
        long tick = player.ticksExisted;
        if (lastRayLogTick[view] != Long.MIN_VALUE && tick - lastRayLogTick[view] < LOG_INTERVAL_TICKS) {
            return;
        }
        lastRayLogTick[view] = tick;
        Vec3 tip = lastRenderedTip[view];
        UralteZauber.debug(
            "[WAND_RAY_EFFECT] view={} tick={} spell={} targetId={} player={} eye={} camera={} look={} "
                + "rayOrigin={} rayDirection={} rayEnd={} rayDistance={} renderedTip={} rayOriginMinusTip={}",
            viewName(view),
            tick,
            spellId,
            targetEntityId,
            vector(player.posX, player.posY, player.posZ),
            vector(eye(player)),
            vector(cameraPosition),
            vector(player.getLookVec()),
            vector(origin),
            vector(direction),
            vector(end),
            number(distance),
            vector(tip),
            vector(difference(origin, tip)));
    }

    private static void captureWorldView(EntityPlayer player, float partialTicks, int view) {
        Matrix4f capturedWorldView = currentModelView();
        Matrix4f inverse = Matrix4f.invert(capturedWorldView, null);
        if (inverse == null) {
            worldView = null;
            inverseWorldView = null;
            return;
        }
        worldView = capturedWorldView;
        inverseWorldView = inverse;
        cameraPosition = ActiveRenderInfo.projectViewFromEntity(player, partialTicks);
        matrixView = view;
        matrixTick = player.ticksExisted;
    }

    /**
     * Converts an absolute world position to the local coordinates consumed by
     * the imminent ItemRenderer#renderItemIn2D call.
     */
    public static Vec3 worldToCurrentItemSpace(EntityPlayer player, ItemRenderType type, Vec3 worldPosition) {
        Minecraft minecraft = Minecraft.getMinecraft();
        int view = minecraft.gameSettings.thirdPersonView;
        if (player == null || worldPosition == null
            || worldView == null
            || matrixView != view
            || Math.abs(player.ticksExisted - matrixTick) > 1
            || view == 0 && type != ItemRenderType.EQUIPPED_FIRST_PERSON
            || view != 0 && type != ItemRenderType.EQUIPPED) {
            return null;
        }

        Matrix4f inverseItemMatrix = Matrix4f.invert(currentModelView(), null);
        if (inverseItemMatrix == null) {
            return null;
        }
        Vector4f relativeWorldPosition = new Vector4f(
            (float) (worldPosition.xCoord - RenderManager.renderPosX),
            (float) (worldPosition.yCoord - RenderManager.renderPosY),
            (float) (worldPosition.zCoord - RenderManager.renderPosZ),
            1);
        Vector4f eyePosition = Matrix4f.transform(worldView, relativeWorldPosition, null);
        Vector4f localPosition = Matrix4f.transform(inverseItemMatrix, eyePosition, null);
        if (Math.abs(localPosition.w) < 1.0E-6F) {
            return null;
        }
        double inverseW = 1 / localPosition.w;
        return Vec3
            .createVectorHelper(localPosition.x * inverseW, localPosition.y * inverseW, localPosition.z * inverseW);
    }

    /** Converts a direction in the current icon plane into an absolute world direction. */
    public static Vec3 currentItemDirectionToWorld(Vec3 localDirection) {
        Minecraft minecraft = Minecraft.getMinecraft();
        int view = minecraft.gameSettings.thirdPersonView;
        if (localDirection == null || inverseWorldView == null || matrixView != view) {
            return null;
        }
        Vector4f eyeDirection = Matrix4f.transform(
            currentModelView(),
            new Vector4f(
                (float) localDirection.xCoord,
                (float) localDirection.yCoord,
                (float) localDirection.zCoord,
                0),
            null);
        Vector4f worldDirection = Matrix4f.transform(inverseWorldView, eyeDirection, null);
        return Vec3.createVectorHelper(worldDirection.x, worldDirection.y, worldDirection.z);
    }

    /** Converts a point in the currently rendered item icon into an absolute world position. */
    public static Vec3 currentItemPositionToWorld(EntityPlayer player, ItemRenderType type, Vec3 localPosition) {
        Minecraft minecraft = Minecraft.getMinecraft();
        int view = minecraft.gameSettings.thirdPersonView;
        if (player == null || localPosition == null
            || inverseWorldView == null
            || matrixView != view
            || Math.abs(player.ticksExisted - matrixTick) > 1
            || view == 0 && type != ItemRenderType.EQUIPPED_FIRST_PERSON
            || view != 0 && type != ItemRenderType.EQUIPPED) {
            return null;
        }
        return renderedWorldPosition(
            currentModelView(),
            new Vector4f((float) localPosition.xCoord, (float) localPosition.yCoord, (float) localPosition.zCoord, 1),
            view);
    }

    /** Projects a point in the currently rendered item icon to physical framebuffer pixels. */
    public static Vec3 currentItemPositionToScreen(Vec3 localPosition) {
        if (localPosition == null) {
            return null;
        }
        Vector4f eyePosition = Matrix4f.transform(
            currentModelView(),
            new Vector4f((float) localPosition.xCoord, (float) localPosition.yCoord, (float) localPosition.zCoord, 1),
            null);
        Vector4f clipPosition = Matrix4f.transform(currentProjection(), eyePosition, null);
        if (Math.abs(clipPosition.w) < 1.0E-6F) {
            return null;
        }

        IntBuffer viewport = BufferUtils.createIntBuffer(16);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
        double inverseW = 1 / clipPosition.w;
        double ndcX = clipPosition.x * inverseW;
        double ndcY = clipPosition.y * inverseW;
        double ndcZ = clipPosition.z * inverseW;
        double x = viewport.get(0) + (ndcX + 1) * viewport.get(2) * 0.5;
        double bottomY = viewport.get(1) + (ndcY + 1) * viewport.get(3) * 0.5;
        double y = Minecraft.getMinecraft().displayHeight - bottomY;
        return Vec3.createVectorHelper(x, y, (ndcZ + 1) * 0.5);
    }

    /** Returns the most recently rendered local-player wand tip when it is still current. */
    public static Vec3 latestRenderedTip(EntityPlayer player, ResourceLocation spellId) {
        Minecraft minecraft = Minecraft.getMinecraft();
        int view = minecraft.gameSettings.thirdPersonView;
        if (player == null || player != minecraft.thePlayer
            || view < 0
            || view >= VIEW_COUNT
            || !spellId.equals(lastRenderedSpell[view])
            || player.ticksExisted - lastRenderedTipTick[view] > 2) {
            return null;
        }
        Vec3 tip = lastRenderedTip[view];
        return tip == null ? null : copy(tip);
    }

    private static Vec3 renderedWorldPosition(Matrix4f renderedMatrix, Vector4f localPosition, int view) {
        if (inverseWorldView == null || matrixView != view) {
            return null;
        }
        Vector4f eyePosition = Matrix4f.transform(renderedMatrix, localPosition, null);
        Vector4f relativeWorldPosition = Matrix4f.transform(inverseWorldView, eyePosition, null);
        if (Math.abs(relativeWorldPosition.w) < 1.0E-6F) {
            return null;
        }
        double inverseW = 1 / relativeWorldPosition.w;
        return Vec3.createVectorHelper(
            RenderManager.renderPosX + relativeWorldPosition.x * inverseW,
            RenderManager.renderPosY + relativeWorldPosition.y * inverseW,
            RenderManager.renderPosZ + relativeWorldPosition.z * inverseW);
    }

    private static Matrix4f currentModelView() {
        return currentMatrix(GL11.GL_MODELVIEW_MATRIX);
    }

    private static Matrix4f currentProjection() {
        return currentMatrix(GL11.GL_PROJECTION_MATRIX);
    }

    private static Matrix4f currentMatrix(int matrixName) {
        FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(matrixName, buffer);
        buffer.rewind();
        Matrix4f matrix = new Matrix4f();
        matrix.load(buffer);
        return matrix;
    }

    private static Vec3 eye(EntityPlayer player) {
        return Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
    }

    private static Vec3 difference(Vec3 first, Vec3 second) {
        return first == null || second == null ? null
            : Vec3.createVectorHelper(
                first.xCoord - second.xCoord,
                first.yCoord - second.yCoord,
                first.zCoord - second.zCoord);
    }

    private static Vec3 copy(Vec3 vector) {
        return Vec3.createVectorHelper(vector.xCoord, vector.yCoord, vector.zCoord);
    }

    private static boolean capturesWandMatrices() {
        return ClientConfig.enableCastingAnimations || ClientConfig.enableWandReadyEffects;
    }

    private static String viewName(int view) {
        return switch (view) {
            case 0 -> "FIRST_PERSON";
            case 1 -> "THIRD_PERSON_BACK";
            case 2 -> "THIRD_PERSON_FRONT";
            default -> "UNKNOWN(" + view + ")";
        };
    }

    private static String vector(Vec3 vector) {
        return vector == null ? "UNAVAILABLE" : vector(vector.xCoord, vector.yCoord, vector.zCoord);
    }

    private static String vector(double x, double y, double z) {
        return String.format(Locale.ROOT, "(%.5f,%.5f,%.5f)", x, y, z);
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.5f", value);
    }

    private WandCastingDiagnostics() {}
}
