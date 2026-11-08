package org.fentanylsolutions.uraltezauber.client.render;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SixthSenseStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import com.github.bsideup.jabel.Desugar;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Sixth Sense's screen treatment and generic through-wall living-entity markers. */
@SideOnly(Side.CLIENT)
public final class SixthSenseOverlay {

    public static final SixthSenseOverlay INSTANCE = new SixthSenseOverlay();

    private static final ResourceLocation SCREEN_OVERLAY = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/sixth_sense_overlay.png");
    private static final ResourceLocation POST_SHADER = new ResourceLocation(
        UralteZauber.MODID,
        "shaders/post/sixth_sense.json");
    private static final ResourceLocation PASSIVE_MARKER = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/sixth_sense_marker_passive.png");
    private static final ResourceLocation HOSTILE_MARKER = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/sixth_sense_marker_hostile.png");
    private static final ResourceLocation PLAYER_MARKER = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/sixth_sense_marker_player.png");

    private EntityPlayer trackedPlayer;
    private boolean wasActive;
    private boolean shaderFailureLogged;
    private final List<ProjectedMarker> projectedMarkers = new ArrayList<>();

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public static void playActivation(EntityLivingBase entity) {
        if (entity == Minecraft.getMinecraft().thePlayer) {
            INSTANCE.startVisuals();
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player != trackedPlayer) {
            if (trackedPlayer != null) {
                stopPostShader();
            }
            trackedPlayer = player;
            wasActive = false;
            projectedMarkers.clear();
        }
        boolean active = isActive(player);
        if (active && !wasActive) {
            startVisuals();
        } else if (active) {
            ensurePostShaderLoaded();
        } else if (wasActive || isPostShaderActive()) {
            BanishBlinkEffect.play();
            stopPostShader();
        }
        wasActive = active;
    }

    private void startVisuals() {
        ensurePostShaderLoaded();
        BanishBlinkEffect.play();
    }

    private void ensurePostShaderLoaded() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!OpenGlHelper.shadersSupported || minecraft.entityRenderer == null) {
            return;
        }
        ShaderGroup activeShader = minecraft.entityRenderer.getShaderGroup();
        if (activeShader != null) {
            return;
        }

        ShaderGroup shader = null;
        try {
            shader = new ShaderGroup(
                minecraft.getTextureManager(),
                minecraft.getResourceManager(),
                minecraft.getFramebuffer(),
                POST_SHADER);
            shader.createBindFramebuffers(minecraft.displayWidth, minecraft.displayHeight);
            minecraft.entityRenderer.theShaderGroup = shader;
            shaderFailureLogged = false;
        } catch (Exception exception) {
            if (shader != null) {
                shader.deleteShaderGroup();
            }
            if (!shaderFailureLogged) {
                UralteZauber.LOG.error("Unable to load the Sixth Sense post-processing shader", exception);
                shaderFailureLogged = true;
            }
        }
    }

    private static void stopPostShader() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.entityRenderer == null) {
            return;
        }
        ShaderGroup activeShader = minecraft.entityRenderer.getShaderGroup();
        if (activeShader != null && POST_SHADER.toString()
            .equals(activeShader.getShaderGroupName())) {
            minecraft.entityRenderer.deactivateShader();
        }
    }

    private static boolean isPostShaderActive() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.entityRenderer == null) {
            return false;
        }
        ShaderGroup activeShader = minecraft.entityRenderer.getShaderGroup();
        return activeShader != null && POST_SHADER.toString()
            .equals(activeShader.getShaderGroupName());
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.HELMET || !isActive(Minecraft.getMinecraft().thePlayer)) {
            return;
        }

        int width = event.resolution.getScaledWidth();
        int height = event.resolution.getScaledHeight();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
            GL11.glColor4f(1, 1, 1, 1);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(SCREEN_OVERLAY);
            drawOverlay(width, height);
            drawProjectedMarkers(width, height);
        } finally {
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        projectedMarkers.clear();
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        PotionEffect effect = activeEffect(player);
        if (effect == null || minecraft.theWorld == null) {
            return;
        }

        double radius = effectRadius(effect);
        if (!Double.isFinite(radius) || radius <= 0) {
            return;
        }

        FloatBuffer modelView = BufferUtils.createFloatBuffer(16);
        FloatBuffer projection = BufferUtils.createFloatBuffer(16);
        IntBuffer viewport = BufferUtils.createIntBuffer(16);
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, modelView);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);

        // A Dire Wolf Pelt tells hostile mobs and players apart from the rest
        boolean pelt = ArtefactAccess.isActive(player, ModItems.CHARM_SIXTH_SENSE);
        for (Object loaded : minecraft.theWorld.loadedEntityList) {
            if (loaded instanceof EntityLivingBase target && target != player && !target.isDead) {
                ResourceLocation marker = !pelt ? PASSIVE_MARKER
                    : target instanceof IMob ? HOSTILE_MARKER
                        : target instanceof EntityPlayer ? PLAYER_MARKER : PASSIVE_MARKER;
                projectMarker(target, player, radius, event.partialTicks, modelView, projection, viewport, marker);
            }
        }
    }

    private void projectMarker(EntityLivingBase target, EntityPlayer player, double radius, float partialTicks,
        FloatBuffer modelView, FloatBuffer projection, IntBuffer viewport, ResourceLocation marker) {
        double distance = player.getDistanceToEntity(target);
        if (distance >= radius) {
            return;
        }
        float alpha = (float) Math.min(1, Math.max(0, 5 * (1 - distance / radius)));
        if (alpha <= 0) {
            return;
        }

        double x = interpolate(target.prevPosX, target.posX, partialTicks) - RenderManager.renderPosX;
        double y = interpolate(target.prevPosY, target.posY, partialTicks) + target.height * 0.6
            - RenderManager.renderPosY;
        double z = interpolate(target.prevPosZ, target.posZ, partialTicks) - RenderManager.renderPosZ;
        FloatBuffer center = BufferUtils.createFloatBuffer(3);
        if (!project(x, y, z, modelView, projection, viewport, center)) {
            return;
        }

        double rightX = modelView.get(0) * 0.6;
        double rightY = modelView.get(4) * 0.6;
        double rightZ = modelView.get(8) * 0.6;
        FloatBuffer edge = BufferUtils.createFloatBuffer(3);
        if (!project(x + rightX, y + rightY, z + rightZ, modelView, projection, viewport, edge)) {
            return;
        }

        double halfSize = Math.hypot(edge.get(0) - center.get(0), edge.get(1) - center.get(1));
        if (halfSize > 0 && Double.isFinite(halfSize)) {
            projectedMarkers.add(new ProjectedMarker(center.get(0), center.get(1), halfSize, alpha, marker));
        }
    }

    private static boolean project(double x, double y, double z, FloatBuffer modelView, FloatBuffer projection,
        IntBuffer viewport, FloatBuffer result) {
        result.clear();
        if (!GLU.gluProject((float) x, (float) y, (float) z, modelView, projection, viewport, result)) {
            return false;
        }
        float depth = result.get(2);
        return depth >= 0 && depth <= 1;
    }

    private static double interpolate(double previous, double current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    private static boolean isActive(EntityPlayer player) {
        return activeEffect(player) != null;
    }

    private static PotionEffect activeEffect(EntityPlayer player) {
        return player == null || ModPotions.sixthSense == null ? null
            : player.getActivePotionEffect(ModPotions.sixthSense);
    }

    private static double effectRadius(PotionEffect effect) {
        try {
            double baseRadius = SpellDataManager.current()
                .require(SpellIds.SIXTH_SENSE)
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS);
            return SixthSenseStats
                .radiusForAmplifier(baseRadius, effect.getAmplifier(), GameplayConfig.rangeIncreasePerLevel);
        } catch (RuntimeException exception) {
            return Double.NaN;
        }
    }

    private static void drawOverlay(int width, int height) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(0, height, -90, 0, 1);
        tessellator.addVertexWithUV(width, height, -90, 1, 1);
        tessellator.addVertexWithUV(width, 0, -90, 1, 0);
        tessellator.addVertexWithUV(0, 0, -90, 0, 0);
        tessellator.draw();
    }

    private void drawProjectedMarkers(int scaledWidth, int scaledHeight) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.displayWidth <= 0 || minecraft.displayHeight <= 0 || projectedMarkers.isEmpty()) {
            return;
        }
        double horizontalScale = scaledWidth / (double) minecraft.displayWidth;
        double verticalScale = scaledHeight / (double) minecraft.displayHeight;
        ResourceLocation bound = null;
        for (ProjectedMarker marker : projectedMarkers) {
            if (marker.texture != bound) {
                bound = marker.texture;
                minecraft.getTextureManager()
                    .bindTexture(bound);
            }
            double x = marker.framebufferX * horizontalScale;
            double y = scaledHeight - marker.framebufferY * verticalScale;
            double halfSize = marker.halfSizePixels * (horizontalScale + verticalScale) * 0.5;
            GL11.glColor4f(1, 1, 1, marker.alpha);
            drawMarker(x, y, halfSize);
        }
    }

    private static void drawMarker(double x, double y, double halfSize) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x - halfSize, y + halfSize, -89, 0, 1);
        tessellator.addVertexWithUV(x + halfSize, y + halfSize, -89, 1, 1);
        tessellator.addVertexWithUV(x + halfSize, y - halfSize, -89, 1, 0);
        tessellator.addVertexWithUV(x - halfSize, y - halfSize, -89, 0, 0);
        tessellator.draw();
    }

    @Desugar
    private record ProjectedMarker(double framebufferX, double framebufferY, double halfSizePixels, float alpha,
        ResourceLocation texture) {}

    private SixthSenseOverlay() {}
}
