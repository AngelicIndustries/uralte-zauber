package industries.angelic.uraltezauber.client.render;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector4f;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.client.audio.ContinuousSpellSounds;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;

/** Captures rendered wand geometry and optionally logs ray-alignment diagnostics. */
@SideOnly(Side.CLIENT)
public final class WandCastingDiagnostics {

    private static final WandCastingDiagnostics INSTANCE = new WandCastingDiagnostics();
    private static final int VIEW_COUNT = 3;
    private static final int HAND_COUNT = CastingHand.values().length;
    private static final int LOG_INTERVAL_TICKS = 10;
    private static final float ICON_DEPTH_CENTER = -0.03125F;
    private static final double FIRST_PERSON_LIGHTNING_EYE_DEPTH = 0.7;
    private static final Vector4f ICON_HANDLE = new Vector4f(0.88F, 0.12F, ICON_DEPTH_CENTER, 1);
    private static final Vector4f ICON_CENTER = new Vector4f(0.5F, 0.5F, ICON_DEPTH_CENTER, 1);

    private static final long[] lastRenderLogTick = { Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE };
    private static final int[] lastRenderUseDuration = { -1, -1, -1 };
    private static final long[] lastRayLogTick = { Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE };
    private static final Vec3[] lastRenderedTip = new Vec3[VIEW_COUNT * HAND_COUNT];
    private static final int[] lastRenderedTipTick = new int[VIEW_COUNT * HAND_COUNT];
    private static final ResourceLocation[] lastRenderedSpell = new ResourceLocation[VIEW_COUNT * HAND_COUNT];

    private static Matrix4f worldView;
    private static Matrix4f inverseWorldView;
    private static Matrix4f inverseWorldProjection;
    private static Vec3 cameraPosition;
    private static final FloatBuffer MATRIX_BUFFER = BufferUtils.createFloatBuffer(16);
    private static final Matrix4f FIRST_PERSON_HAND_BASE = new Matrix4f();
    private static int firstPersonHandTick = Integer.MIN_VALUE;
    private static float firstPersonHandPartialTicks = Float.NaN;
    private static int matrixView = -1;
    private static int matrixTick = Integer.MIN_VALUE;
    private static float lastPartialTicks;
    private static Vec3 lastRayOrigin;
    private static Vec3 lastRayEnd;
    private static ResourceLocation lastRaySpell;
    private static long rayAlignmentSequence;
    private static FirstPersonRayAlignment pendingFirstPersonRayAlignment;

    static {
        Arrays.fill(lastRenderedTipTick, Integer.MIN_VALUE);
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    static float renderPartialTicks() {
        return lastPartialTicks;
    }

    /** Captures the live hand-frame matrix before ItemRenderer applies equip, swing, and icon transforms. */
    public static void captureFirstPersonHandFrame(float partialTicks, ItemStack renderedStack) {
        Minecraft minecraft = Minecraft.getMinecraft();
        lastPartialTicks = partialTicks;
        EntityPlayer player = minecraft.thePlayer;
        if (player == null || !capturesItemMatrices(player) && !needsItemMatrices(player, renderedStack)) return;
        CastingHand renderedHand = WandCastingAnimations.renderedHand(player, renderedStack);
        int tick = player.ticksExisted;
        if (!FirstPersonHandFrameCapture
            .shouldReplace(renderedHand, tick, partialTicks, firstPersonHandTick, firstPersonHandPartialTicks)) {
            return;
        }
        readMatrix(GL11.GL_MODELVIEW_MATRIX, FIRST_PERSON_HAND_BASE);
        firstPersonHandTick = tick;
        firstPersonHandPartialTicks = partialTicks;
        if (UralteZauber.isDebugMode()) {
            cameraPosition = firstPersonCameraBasis(player, partialTicks).eye;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void captureFirstPersonWorldView(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        lastPartialTicks = event.partialTicks;
        if (minecraft.gameSettings.thirdPersonView == 0 && capturesItemMatrices(minecraft.thePlayer)) {
            captureWorldView(minecraft.thePlayer, event.partialTicks, 0);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void captureThirdPersonWorldView(RenderLivingEvent.Pre event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (event.entity == minecraft.thePlayer && minecraft.gameSettings.thirdPersonView != 0
            && capturesItemMatrices(minecraft.thePlayer)) {
            captureWorldView(minecraft.thePlayer, lastPartialTicks, minecraft.gameSettings.thirdPersonView);
        }
    }

    public static void logRenderedWand(EntityPlayer player, ItemRenderType type, CastingHand hand,
        ResourceLocation spellId) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (player == null || player != minecraft.thePlayer || !LightningWandTipPolicy.usesExactTip(spellId)) {
            return;
        }
        Vec3 tip = captureRenderedTip(player, type, hand, spellId);
        if (tip == null || !SpellCasting.isContinuousRaySpell(spellId)) {
            return;
        }
        int view = minecraft.gameSettings.thirdPersonView;

        Matrix4f renderedMatrix = currentModelView();
        Vec3 handle = renderedWorldPosition(renderedMatrix, ICON_HANDLE, view);
        Vec3 center = renderedWorldPosition(renderedMatrix, ICON_CENTER, view);
        logFirstPersonWalkingAlignment(player, type, hand, spellId, renderedMatrix, tip);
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

    /**
     * Captures the tip of a wand whose selected spell needs it outside a cast, in the normal pose: a lightning spell's,
     * or a channelled spell's, which smokes from it when tuned past what the wand carries.
     */
    public static void captureSelectedWandTip(EntityPlayer player, ItemStack renderedStack, ItemRenderType type) {
        if (player == null || renderedStack == null || !(renderedStack.getItem() instanceof WandItem wand)) {
            return;
        }
        CastingHand hand = WandCastingAnimations.renderedHand(player, renderedStack);
        int slotCount = wand.getSpellSlotCount(renderedStack);
        if (hand == null || slotCount <= 0) {
            return;
        }
        ResourceLocation spellId = WandData.getSelectedSpell(renderedStack, slotCount);
        if (LightningWandTipPolicy.usesExactTip(spellId)
            || industries.angelic.uraltezauber.common.magic.ChanneledSpells.isChanneled(spellId)) {
            captureRenderedTip(player, type, hand, spellId);
        }
    }

    static void captureFirstPersonRayAlignment(EntityPlayer player, CastingHand hand, Vec3 worldTarget,
        Vec3 localTarget, Vec3 rotatedTip, Vec3 correction) {
        if (!UralteZauber.isDebugMode() || player == null) {
            return;
        }
        pendingFirstPersonRayAlignment = new FirstPersonRayAlignment(
            player.ticksExisted,
            hand,
            lastPartialTicks,
            copy(worldTarget),
            copy(localTarget),
            copy(rotatedTip),
            copy(correction),
            currentModelView());
    }

    static void logFirstPersonRayAlignmentFailure(EntityPlayer player, ItemRenderType type, CastingHand hand,
        Vec3 worldTarget) {
        if (!UralteZauber.isDebugMode() || player == null || !isWalking(player)) {
            return;
        }
        UralteZauber.debug(
            "[WAND_RAY_ALIGN_FAIL] seq={} tick={} partial={} renderType={} hand={} prevPos={} pos={} "
                + "step={} renderPos={} camera={} targetWorld={} matrixView={} matrixTick={} worldView={} itemMatrix={}",
            ++rayAlignmentSequence,
            player.ticksExisted,
            number(lastPartialTicks),
            type,
            hand,
            vector(player.prevPosX, player.prevPosY, player.prevPosZ),
            vector(player.posX, player.posY, player.posZ),
            vector(player.posX - player.prevPosX, player.posY - player.prevPosY, player.posZ - player.prevPosZ),
            vector(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ),
            vector(cameraPosition),
            vector(worldTarget),
            matrixView < 0 ? "NONE" : viewName(matrixView),
            matrixTick,
            matrix(worldView),
            matrix(currentModelView()));
    }

    static void logSkippedFirstPersonRayTransform(EntityPlayer player, ItemStack renderedStack, ItemRenderType type,
        String reason) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!UralteZauber.isDebugMode() || player == null
            || player != minecraft.thePlayer
            || minecraft.gameSettings.thirdPersonView != 0
            || type != ItemRenderType.EQUIPPED_FIRST_PERSON
            || renderedStack == null
            || !(renderedStack.getItem() instanceof WandItem wand)
            || !isWalking(player)) {
            return;
        }
        int slotCount = wand.getSpellSlotCount(renderedStack);
        if (slotCount <= 0) {
            return;
        }
        ResourceLocation spellId = WandData.getSelectedSpell(renderedStack, slotCount);
        if (!SpellCasting.isContinuousRaySpell(spellId)) {
            return;
        }
        CastingHand renderedHand = WandCastingAnimations.renderedHand(player, renderedStack);
        ItemStack activeStack = player.getItemInUse();
        boolean soundConfirmed = ContinuousSpellSounds.INSTANCE.isCasting(player.getEntityId(), spellId);
        UralteZauber.debug(
            "[WAND_RAY_TRANSFORM_SKIP] seq={} tick={} partial={} reason={} renderType={} spell={} "
                + "renderedHand={} activeHand={} using={} useTicks={} renderedIsActive={} renderedIsHeld={} "
                + "soundConfirmed={} prevPos={} pos={} step={} walk={} prevWalk={} itemMatrix={}",
            ++rayAlignmentSequence,
            player.ticksExisted,
            number(lastPartialTicks),
            reason,
            type,
            spellId,
            renderedHand,
            PlayerHandCompat.getActiveHand(player),
            player.isUsingItem(),
            player.getItemInUseDuration(),
            renderedStack == activeStack,
            renderedHand != null && renderedStack == PlayerHandCompat.getItem(player, renderedHand),
            soundConfirmed,
            vector(player.prevPosX, player.prevPosY, player.prevPosZ),
            vector(player.posX, player.posY, player.posZ),
            vector(player.posX - player.prevPosX, player.posY - player.prevPosY, player.posZ - player.prevPosZ),
            number(player.distanceWalkedModified),
            number(player.prevDistanceWalkedModified),
            matrix(currentModelView()));
    }

    private static void logFirstPersonWalkingAlignment(EntityPlayer player, ItemRenderType type, CastingHand hand,
        ResourceLocation spellId, Matrix4f renderedMatrix, Vec3 renderedTip) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!UralteZauber.isDebugMode() || minecraft.gameSettings.thirdPersonView != 0
            || type != ItemRenderType.EQUIPPED_FIRST_PERSON
            || !isWalking(player)) {
            return;
        }

        FirstPersonRayAlignment alignment = pendingFirstPersonRayAlignment;
        pendingFirstPersonRayAlignment = null;
        if (alignment == null || alignment.tick != player.ticksExisted || alignment.hand != hand) {
            UralteZauber.debug(
                "[WAND_RAY_WALK_MISSING] seq={} tick={} partial={} useTicks={} spell={} hand={} "
                    + "pendingTick={} pendingHand={} prevPos={} pos={} step={} walk={} prevWalk={} matrixView={} "
                    + "matrixTick={} finalItem={}",
                ++rayAlignmentSequence,
                player.ticksExisted,
                number(lastPartialTicks),
                player.getItemInUseDuration(),
                spellId,
                hand,
                alignment == null ? "NONE" : alignment.tick,
                alignment == null ? "NONE" : alignment.hand,
                vector(player.prevPosX, player.prevPosY, player.prevPosZ),
                vector(player.posX, player.posY, player.posZ),
                vector(player.posX - player.prevPosX, player.posY - player.prevPosY, player.posZ - player.prevPosZ),
                number(player.distanceWalkedModified),
                number(player.prevDistanceWalkedModified),
                matrixView < 0 ? "NONE" : viewName(matrixView),
                matrixTick,
                matrix(renderedMatrix));
            return;
        }

        float partialTicks = MathHelper.clamp_float(alignment.partialTicks, 0, 1);
        double interpolatedX = player.prevPosX + (player.posX - player.prevPosX) * partialTicks;
        double interpolatedY = player.prevPosY + (player.posY - player.prevPosY) * partialTicks;
        double interpolatedZ = player.prevPosZ + (player.posZ - player.prevPosZ) * partialTicks;
        Vec3 interpolatedLook = player.getLook(partialTicks);
        Vec3 targetMinusTip = difference(alignment.worldTarget, renderedTip);
        UralteZauber.debug(
            "[WAND_RAY_WALK] seq={} tick={} partial={} useTicks={} spell={} hand={} "
                + "prevPos={} pos={} interpolatedPos={} step={} motion={} renderPos={} camera={} "
                + "walk={} prevWalk={} cameraYaw={} prevCameraYaw={} cameraPitch={} prevCameraPitch={} "
                + "yaw={} prevYaw={} pitch={} prevPitch={} look={} targetWorld={} targetLocal={} "
                + "rotatedTipLocal={} correction={} renderedTip={} targetMinusTip={} "
                + "preItem={} finalItem={} worldView={} matrixView={} matrixTick={}",
            ++rayAlignmentSequence,
            player.ticksExisted,
            number(partialTicks),
            player.getItemInUseDuration(),
            spellId,
            hand,
            vector(player.prevPosX, player.prevPosY, player.prevPosZ),
            vector(player.posX, player.posY, player.posZ),
            vector(interpolatedX, interpolatedY, interpolatedZ),
            vector(player.posX - player.prevPosX, player.posY - player.prevPosY, player.posZ - player.prevPosZ),
            vector(player.motionX, player.motionY, player.motionZ),
            vector(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ),
            vector(cameraPosition),
            number(player.distanceWalkedModified),
            number(player.prevDistanceWalkedModified),
            number(player.cameraYaw),
            number(player.prevCameraYaw),
            number(player.cameraPitch),
            number(player.prevCameraPitch),
            number(player.rotationYaw),
            number(player.prevRotationYaw),
            number(player.rotationPitch),
            number(player.prevRotationPitch),
            vector(interpolatedLook),
            vector(alignment.worldTarget),
            vector(alignment.localTarget),
            vector(alignment.rotatedTip),
            vector(alignment.correction),
            vector(renderedTip),
            vector(targetMinusTip),
            matrix(alignment.itemMatrix),
            matrix(renderedMatrix),
            matrix(worldView),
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
        Vec3 tip = latestRenderedTip(player, spellId, PlayerHandCompat.getActiveHand(player));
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
        Matrix4f capturedWorldProjection = currentProjection();
        Matrix4f inverseView = Matrix4f.invert(capturedWorldView, null);
        Matrix4f inverseProjection = Matrix4f.invert(capturedWorldProjection, null);
        if (inverseView == null || inverseProjection == null) {
            worldView = null;
            inverseWorldView = null;
            inverseWorldProjection = null;
            return;
        }
        worldView = capturedWorldView;
        inverseWorldView = inverseView;
        inverseWorldProjection = inverseProjection;
        if (UralteZauber.isDebugMode()) cameraPosition = ActiveRenderInfo.projectViewFromEntity(player, partialTicks);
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
        if (view == 0) {
            return worldToFirstPersonItemSpace(player, type, worldPosition);
        }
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

    private static Vec3 worldToFirstPersonItemSpace(EntityPlayer player, ItemRenderType type, Vec3 worldPosition) {
        if (player == null || worldPosition == null
            || type != ItemRenderType.EQUIPPED_FIRST_PERSON
            || firstPersonHandTick != player.ticksExisted) {
            return null;
        }
        Matrix4f inverseItemMatrix = Matrix4f.invert(currentModelView(), null);
        if (inverseItemMatrix == null) {
            return null;
        }

        CameraBasis camera = firstPersonCameraBasis(player, lastPartialTicks);
        Vec3 relative = Vec3.createVectorHelper(
            worldPosition.xCoord - camera.eye.xCoord,
            worldPosition.yCoord - camera.eye.yCoord,
            worldPosition.zCoord - camera.eye.zCoord);
        Vector4f unbobbedEyePosition = new Vector4f(
            (float) relative.dotProduct(camera.right),
            (float) relative.dotProduct(camera.up),
            (float) -relative.dotProduct(camera.forward),
            1);
        Vector4f eyePosition = Matrix4f.transform(FIRST_PERSON_HAND_BASE, unbobbedEyePosition, null);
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
    public static Vec3 latestRenderedTip(EntityPlayer player, ResourceLocation spellId, CastingHand hand) {
        Minecraft minecraft = Minecraft.getMinecraft();
        int view = minecraft.gameSettings.thirdPersonView;
        if (player == null || player != minecraft.thePlayer || hand == null || view < 0 || view >= VIEW_COUNT) {
            return null;
        }
        int slot = tipSlot(view, hand);
        if (!spellId.equals(lastRenderedSpell[slot]) || player.ticksExisted - lastRenderedTipTick[slot] > 2) {
            return null;
        }
        Vec3 tip = lastRenderedTip[slot];
        return tip == null ? null : copy(tip);
    }

    static Vec3 captureRenderedTip(EntityPlayer player, ItemRenderType type, CastingHand hand,
        ResourceLocation spellId) {
        Minecraft minecraft = Minecraft.getMinecraft();
        int view = minecraft.gameSettings.thirdPersonView;
        if (player == null || player != minecraft.thePlayer
            || view < 0
            || view >= VIEW_COUNT
            || view == 0 && type != ItemRenderType.EQUIPPED_FIRST_PERSON
            || view != 0 && type != ItemRenderType.EQUIPPED) {
            return null;
        }
        Vec3 localTip = LightningWandTipPolicy.localTip();
        LightningWandTipCad.captureItemProjection(player, type, hand, spellId, localTip);
        Matrix4f renderedMatrix = currentModelView();
        Vector4f renderedLocalTip = new Vector4f(
            (float) localTip.xCoord,
            (float) localTip.yCoord,
            (float) localTip.zCoord,
            1);
        Vec3 tip = view == 0
            ? renderedFirstPersonWorldPositionAtDepth(
                renderedMatrix,
                renderedLocalTip,
                FIRST_PERSON_LIGHTNING_EYE_DEPTH)
            : renderedWorldPosition(renderedMatrix, renderedLocalTip, view);
        if (tip != null) {
            int slot = tipSlot(view, hand);
            lastRenderedTip[slot] = tip;
            lastRenderedTipTick[slot] = player.ticksExisted;
            lastRenderedSpell[slot] = spellId;
        }
        return tip;
    }

    private static int tipSlot(int view, CastingHand hand) {
        return view * HAND_COUNT + hand.ordinal();
    }

    private static Vec3 renderedWorldPosition(Matrix4f renderedMatrix, Vector4f localPosition, int view) {
        if (view == 0) {
            return renderedFirstPersonWorldPosition(renderedMatrix, localPosition);
        }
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

    private static Vec3 renderedFirstPersonWorldPosition(Matrix4f renderedMatrix, Vector4f localPosition) {
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (player == null || inverseWorldView == null
            || inverseWorldProjection == null
            || matrixView != 0
            || Math.abs(player.ticksExisted - matrixTick) > 1
            || firstPersonHandTick != player.ticksExisted) {
            return null;
        }

        Vector4f handEyePosition = Matrix4f.transform(renderedMatrix, localPosition, null);
        Vector4f worldEyePosition = reprojectEyePosition(handEyePosition, currentProjection(), inverseWorldProjection);
        if (worldEyePosition == null) {
            return null;
        }

        Vector4f relativeWorldPosition = Matrix4f.transform(inverseWorldView, worldEyePosition, null);
        if (Math.abs(relativeWorldPosition.w) < 1.0E-6F) {
            return null;
        }
        double inverseW = 1 / relativeWorldPosition.w;
        return Vec3.createVectorHelper(
            RenderManager.renderPosX + relativeWorldPosition.x * inverseW,
            RenderManager.renderPosY + relativeWorldPosition.y * inverseW,
            RenderManager.renderPosZ + relativeWorldPosition.z * inverseW);
    }

    /**
     * Places a first-person point on the same framebuffer pixel at a stable world-camera depth. Item projection depth
     * is intentionally ignored: shader packs use a much shallower hand projection than the world, which otherwise
     * puts the captured wand tip almost on the near plane and turns the lightning tube into a huge ribbon.
     */
    private static Vec3 renderedFirstPersonWorldPositionAtDepth(Matrix4f renderedMatrix, Vector4f localPosition,
        double eyeDepth) {
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (player == null || inverseWorldView == null
            || inverseWorldProjection == null
            || matrixView != 0
            || Math.abs(player.ticksExisted - matrixTick) > 1
            || firstPersonHandTick != player.ticksExisted) {
            return null;
        }

        Vector4f handEyePosition = Matrix4f.transform(renderedMatrix, localPosition, null);
        Vector4f worldEyePosition = reprojectEyePositionAtDepth(
            handEyePosition,
            currentProjection(),
            inverseWorldProjection,
            eyeDepth);
        if (worldEyePosition == null) {
            return null;
        }

        Vector4f relativeWorldPosition = Matrix4f.transform(inverseWorldView, worldEyePosition, null);
        if (Math.abs(relativeWorldPosition.w) < 1.0E-6F) {
            return null;
        }
        double inverseW = 1 / relativeWorldPosition.w;
        return Vec3.createVectorHelper(
            RenderManager.renderPosX + relativeWorldPosition.x * inverseW,
            RenderManager.renderPosY + relativeWorldPosition.y * inverseW,
            RenderManager.renderPosZ + relativeWorldPosition.z * inverseW);
    }

    /** Maps an eye-space point between projections while preserving its exact normalized screen position. */
    static Vector4f reprojectEyePosition(Vector4f sourceEyePosition, Matrix4f sourceProjection,
        Matrix4f inverseTargetProjection) {
        if (sourceEyePosition == null || sourceProjection == null || inverseTargetProjection == null) {
            return null;
        }
        Vector4f sourceClipPosition = Matrix4f.transform(sourceProjection, sourceEyePosition, null);
        if (Math.abs(sourceClipPosition.w) < 1.0E-6F) {
            return null;
        }
        float inverseClipW = 1 / sourceClipPosition.w;
        Vector4f normalizedClipPosition = new Vector4f(
            sourceClipPosition.x * inverseClipW,
            sourceClipPosition.y * inverseClipW,
            sourceClipPosition.z * inverseClipW,
            1);
        Vector4f targetEyePosition = Matrix4f.transform(inverseTargetProjection, normalizedClipPosition, null);
        if (Math.abs(targetEyePosition.w) < 1.0E-6F) {
            return null;
        }
        float inverseEyeW = 1 / targetEyePosition.w;
        targetEyePosition.scale(inverseEyeW);
        targetEyePosition.w = 1;
        return targetEyePosition;
    }

    /** Maps an eye-space point between projections while choosing an explicit target-camera depth. */
    static Vector4f reprojectEyePositionAtDepth(Vector4f sourceEyePosition, Matrix4f sourceProjection,
        Matrix4f inverseTargetProjection, double targetEyeDepth) {
        if (sourceEyePosition == null || sourceProjection == null
            || inverseTargetProjection == null
            || !Double.isFinite(targetEyeDepth)
            || targetEyeDepth <= 0) {
            return null;
        }
        Vector4f sourceClipPosition = Matrix4f.transform(sourceProjection, sourceEyePosition, null);
        if (Math.abs(sourceClipPosition.w) < 1.0E-6F) {
            return null;
        }
        float inverseClipW = 1 / sourceClipPosition.w;
        float normalizedX = sourceClipPosition.x * inverseClipW;
        float normalizedY = sourceClipPosition.y * inverseClipW;
        Vector4f near = unprojectNormalized(normalizedX, normalizedY, -1, inverseTargetProjection);
        Vector4f far = unprojectNormalized(normalizedX, normalizedY, 1, inverseTargetProjection);
        if (near == null || far == null || Math.abs(far.z - near.z) < 1.0E-6F) {
            return null;
        }
        double progress = (-targetEyeDepth - near.z) / (far.z - near.z);
        if (!Double.isFinite(progress)) {
            return null;
        }
        return new Vector4f(
            (float) (near.x + (far.x - near.x) * progress),
            (float) (near.y + (far.y - near.y) * progress),
            (float) -targetEyeDepth,
            1);
    }

    private static Vector4f unprojectNormalized(float x, float y, float z, Matrix4f inverseProjection) {
        Vector4f eyePosition = Matrix4f.transform(inverseProjection, new Vector4f(x, y, z, 1), null);
        if (Math.abs(eyePosition.w) < 1.0E-6F) {
            return null;
        }
        eyePosition.scale(1 / eyePosition.w);
        eyePosition.w = 1;
        return eyePosition;
    }

    private static CameraBasis firstPersonCameraBasis(EntityPlayer player, float partialTicks) {
        float clampedPartialTicks = MathHelper.clamp_float(partialTicks, 0, 1);
        Vec3 forward = player.getLook(clampedPartialTicks)
            .normalize();
        double horizontalLength = Math.sqrt(forward.xCoord * forward.xCoord + forward.zCoord * forward.zCoord);
        Vec3 right = horizontalLength < 1.0E-6 ? Vec3.createVectorHelper(1, 0, 0)
            : Vec3.createVectorHelper(-forward.zCoord / horizontalLength, 0, forward.xCoord / horizontalLength);
        Vec3 up = Vec3
            .createVectorHelper(
                -right.zCoord * forward.yCoord,
                right.zCoord * forward.xCoord - right.xCoord * forward.zCoord,
                right.xCoord * forward.yCoord)
            .normalize();
        Vec3 eye = Vec3.createVectorHelper(
            player.prevPosX + (player.posX - player.prevPosX) * clampedPartialTicks,
            player.prevPosY + (player.posY - player.prevPosY) * clampedPartialTicks + player.getEyeHeight(),
            player.prevPosZ + (player.posZ - player.prevPosZ) * clampedPartialTicks);
        return new CameraBasis(eye, right, up, forward);
    }

    private static Matrix4f currentModelView() {
        return currentMatrix(GL11.GL_MODELVIEW_MATRIX);
    }

    private static Matrix4f currentProjection() {
        return currentMatrix(GL11.GL_PROJECTION_MATRIX);
    }

    private static Matrix4f currentMatrix(int matrixName) {
        Matrix4f matrix = new Matrix4f();
        readMatrix(matrixName, matrix);
        return matrix;
    }

    private static void readMatrix(int matrixName, Matrix4f matrix) {
        MATRIX_BUFFER.clear();
        GL11.glGetFloat(matrixName, MATRIX_BUFFER);
        MATRIX_BUFFER.rewind();
        matrix.load(MATRIX_BUFFER);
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

    private static boolean isWalking(EntityPlayer player) {
        double stepX = player.posX - player.prevPosX;
        double stepZ = player.posZ - player.prevPosZ;
        return stepX * stepX + stepZ * stepZ > 1.0E-8
            || Math.abs(player.distanceWalkedModified - player.prevDistanceWalkedModified) > 1.0E-5;
    }

    private static boolean capturesItemMatrices(EntityPlayer player) {
        // The outer hand pass supplies the unmirrored frame even when only the offhand needs it.
        return player != null && (needsItemMatrices(player, PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND))
            || needsItemMatrices(player, PlayerHandCompat.getItem(player, CastingHand.OFF_HAND))
            || industries.angelic.uraltezauber.client.input.WandBlockUse.tapping(player));
    }

    static boolean needsItemMatrices(EntityPlayer player, ItemStack stack) {
        return stack != null
            && (stack.getItem() instanceof WandItem || SpectralItemEffects.needsMatrixCapture(player, stack));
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

    private static String matrix(Matrix4f matrix) {
        if (matrix == null) {
            return "UNAVAILABLE";
        }
        return String.format(
            Locale.ROOT,
            "x=(%.5f,%.5f,%.5f) y=(%.5f,%.5f,%.5f) z=(%.5f,%.5f,%.5f) t=(%.5f,%.5f,%.5f)",
            matrix.m00,
            matrix.m01,
            matrix.m02,
            matrix.m10,
            matrix.m11,
            matrix.m12,
            matrix.m20,
            matrix.m21,
            matrix.m22,
            matrix.m30,
            matrix.m31,
            matrix.m32);
    }

    private static final class CameraBasis {

        private final Vec3 eye;
        private final Vec3 right;
        private final Vec3 up;
        private final Vec3 forward;

        private CameraBasis(Vec3 eye, Vec3 right, Vec3 up, Vec3 forward) {
            this.eye = eye;
            this.right = right;
            this.up = up;
            this.forward = forward;
        }
    }

    private static final class FirstPersonRayAlignment {

        private final int tick;
        private final CastingHand hand;
        private final float partialTicks;
        private final Vec3 worldTarget;
        private final Vec3 localTarget;
        private final Vec3 rotatedTip;
        private final Vec3 correction;
        private final Matrix4f itemMatrix;

        private FirstPersonRayAlignment(int tick, CastingHand hand, float partialTicks, Vec3 worldTarget,
            Vec3 localTarget, Vec3 rotatedTip, Vec3 correction, Matrix4f itemMatrix) {
            this.tick = tick;
            this.hand = hand;
            this.partialTicks = partialTicks;
            this.worldTarget = worldTarget;
            this.localTarget = localTarget;
            this.rotatedTip = rotatedTip;
            this.correction = correction;
            this.itemMatrix = itemMatrix;
        }
    }

    private WandCastingDiagnostics() {}
}
