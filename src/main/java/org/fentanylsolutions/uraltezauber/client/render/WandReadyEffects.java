package org.fentanylsolutions.uraltezauber.client.render;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.client.particle.ReadySpellParticles;
import org.fentanylsolutions.uraltezauber.client.particle.ReadySpellParticles.Palette;
import org.fentanylsolutions.uraltezauber.client.render.WandHelixTuning.Profile;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector4f;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Positions the selected spell's ready aura on the actually rendered wand. */
@SideOnly(Side.CLIENT)
public final class WandReadyEffects {

    private static final double ITEM_THICKNESS = 0.0625;
    private static final double ITEM_MID_DEPTH = -ITEM_THICKNESS * 0.5;
    // Centre of the crystal's actual 16x16 texture footprint. This is lower
    // than the ray-tip anchor, which sits on the crystal's outermost pixel.
    private static final double CRYSTAL_X = 0.125;
    private static final double CRYSTAL_Y = 0.828125;
    private static final double INVERSE_SQRT_TWO = 0.7071067811865476;
    private static final ResourceLocation VANILLA_PARTICLES = new ResourceLocation("textures/particle/particles.png");
    private static final int STABLE_UNDEAD_TEXTURE_INDEX = 135;
    private static final int STABLE_SPARKLE_FRAME = 0;
    private static final int STABLE_FLAME_FRAME = 1;
    private static final int TRAIL_SAMPLES = 6;
    private static final double TRAIL_PHASE_STEP = 0.13;
    private static final double TRAIL_END_ALPHA = 0.08;
    private static final double TRAIL_FADE_EXPONENT = 2.2;
    private static final float PARTICLE_CORE_DEPTH_ALPHA_THRESHOLD = 0.18F;
    private static final double VANILLA_EMISSIVE_SCALE = 1.08;
    private static final float VANILLA_EMISSIVE_ALPHA = 0.28F;
    private static final double SHADER_EMISSIVE_OUTER_SCALE = 1.25;
    private static final float SHADER_EMISSIVE_OUTER_ALPHA = 0.36F;
    private static final double SHADER_EMISSIVE_CORE_SCALE = 1.05;
    private static final float SHADER_EMISSIVE_CORE_ALPHA = 0.9F;
    private static final float BSL_CRYSTAL_GLOW_SCALE = 0.52F;
    private static final int LIGHTNING_BRANCH_DEPTH = 3;
    private static final int LIGHTNING_GAP_COUNT = 3;
    private static final double LIGHTNING_GAP_HALF_WIDTH = 0.0275;
    private static final double LIGHTNING_TREE_MORPH_RATE = 3.2;
    private static final List<Vec3[]> NO_LIGHTNING_FORKS = Collections.emptyList();
    private static final int[] lastGeometryLogTick = { Integer.MIN_VALUE, Integer.MIN_VALUE };

    public static void renderAfterWand(EntityPlayer player, ItemStack renderedStack, int pass, ItemRenderType type) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!ClientConfig.enableWandReadyEffects || player == null
            || player != minecraft.thePlayer
            || WandHelixPreview.isEnabled()
            || renderedStack == null
            || pass != 0
            || !matchesCurrentView(minecraft, type)) {
            return;
        }
        CastingHand hand = WandCastingAnimations.renderedHand(player, renderedStack);
        if (hand == null) {
            return;
        }
        ItemStack heldStack = PlayerHandCompat.getItem(player, hand);
        SpellDefinition readySpell = resolveReadySpell(player, heldStack);
        if (readySpell == null) {
            return;
        }

        Palette palette = ReadySpellParticles.palette(readySpell.getElement());
        Profile profile = WandHelixTuning.shared();
        double time = Minecraft.getSystemTime() / 1000.0;
        renderCrystalAura(
            minecraft,
            readySpell,
            palette,
            profile,
            time,
            crystalMask(player.getItemIcon(renderedStack, pass)));
        logGeometry(player, type, hand, readySpell, profile, time);
    }

    static void renderPreview(Minecraft minecraft, EntityPlayer player, ItemStack stack, IIcon icon) {
        SpellDefinition readySpell = resolveReadySpell(player, stack);
        if (readySpell == null || icon == null) {
            return;
        }
        Palette palette = ReadySpellParticles.palette(readySpell.getElement());
        renderCrystalAura(
            minecraft,
            readySpell,
            palette,
            WandHelixTuning.shared(),
            Minecraft.getSystemTime() / 1000.0,
            crystalMask(icon));
    }

    private static void renderCrystalAura(Minecraft minecraft, SpellDefinition spell, Palette palette, Profile profile,
        double time, ResourceLocation crystalMask) {
        Matrix4f itemMatrix = currentModelView();
        double itemScale = itemScale(itemMatrix);
        boolean shaderPackActive = ShaderPackCompatibility.isShaderPackActive();
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            if (crystalMask != null) {
                drawCrystalGlow(crystalMask, palette, time, shaderPackActive);
            }

            if (profile.occlusion()) {
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            } else {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            if (spell.getElement() == SpellElement.LIGHTNING) {
                renderLightningHelix(time, profile, itemMatrix, itemScale);
            } else {
                renderParticleHelix(
                    minecraft,
                    spell.getElement(),
                    time,
                    palette,
                    profile,
                    itemMatrix,
                    itemScale,
                    shaderPackActive);
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static void logGeometry(EntityPlayer player, ItemRenderType type, CastingHand hand,
        SpellDefinition readySpell, Profile profile, double time) {
        int previousLogTick = lastGeometryLogTick[hand.ordinal()];
        if (!UralteZauber.isDebugMode()
            || previousLogTick != Integer.MIN_VALUE && player.ticksExisted - previousLogTick < 10) {
            return;
        }
        lastGeometryLogTick[hand.ordinal()] = player.ticksExisted;

        String wandQuad = screenPoints(
            Vec3.createVectorHelper(0, 0, 0),
            Vec3.createVectorHelper(1, 0, 0),
            Vec3.createVectorHelper(1, 1, 0),
            Vec3.createVectorHelper(0, 1, 0));
        String maskBounds = screenPoints(
            Vec3.createVectorHelper(0, 0, 0),
            Vec3.createVectorHelper(1, 0, 0),
            Vec3.createVectorHelper(1, 1, 0),
            Vec3.createVectorHelper(0, 1, 0));
        Vec3 crystalCentre = crystalCentre(profile);
        Vec3 crystalScreen = WandCastingDiagnostics.currentItemPositionToScreen(crystalCentre);
        Vec3 crystalWorld = WandCastingDiagnostics.currentItemPositionToWorld(player, type, crystalCentre);

        UralteZauber.debug(
            "[WAND_READY_GEOMETRY] view={} type={} tick={} hand={} spell={} display={}x{} "
                + "wandQuadScreen={} crystalLocal={} crystalScreen={} crystalWorld={} maskBoundsScreen={}",
            viewName(Minecraft.getMinecraft().gameSettings.thirdPersonView),
            type,
            player.ticksExisted,
            hand,
            readySpell.getId(),
            Minecraft.getMinecraft().displayWidth,
            Minecraft.getMinecraft().displayHeight,
            wandQuad,
            point(crystalCentre),
            point(crystalScreen),
            point(crystalWorld),
            maskBounds);

        StringBuilder helix = new StringBuilder();
        double axis = Math.toRadians(profile.axis() + 45);
        double axisX = Math.cos(axis);
        double axisY = Math.sin(axis);
        double radialX = axisY;
        double radialY = -axisX;
        for (int segment = 0; segment < profile.count(); segment++) {
            double progress = (double) segment / (profile.count() - 1);
            double angle = time * profile.speed() + Math.toRadians(profile.phase())
                + progress * Math.PI * 2 * profile.turns();
            double along = -profile.length() * 0.5 + progress * profile.length();
            double radial = Math.cos(angle) * profile.radius();
            double depthPhase = Math.sin(angle);
            double x = anchorX(profile) + axisX * along + radialX * radial;
            double y = anchorY(profile) + axisY * along + radialY * radial;
            double z = ITEM_MID_DEPTH + profile.z() + depthPhase * profile.depth();
            double size = profile.size() * (1 + profile.nearScale() * depthPhase);
            Vec3 local = Vec3.createVectorHelper(x, y, z);
            if (helix.length() > 0) {
                helix.append(' ');
            }
            helix.append(segment)
                .append(":local=")
                .append(point(local))
                .append(",screen=")
                .append(point(WandCastingDiagnostics.currentItemPositionToScreen(local)))
                .append(",size=")
                .append(String.format(Locale.ROOT, "%.5f", size));
        }
        UralteZauber.debug("[WAND_READY_HELIX] {}", helix);
    }

    private static String screenPoints(Vec3... points) {
        StringBuilder result = new StringBuilder("[");
        for (int index = 0; index < points.length; index++) {
            if (index > 0) {
                result.append(' ');
            }
            result.append(index)
                .append(':')
                .append(point(WandCastingDiagnostics.currentItemPositionToScreen(points[index])));
        }
        return result.append(']')
            .toString();
    }

    private static String point(Vec3 point) {
        return point == null ? "UNAVAILABLE"
            : String.format(Locale.ROOT, "(%.5f,%.5f,%.5f)", point.xCoord, point.yCoord, point.zCoord);
    }

    private static String viewName(int view) {
        return switch (view) {
            case 0 -> "FIRST_PERSON";
            case 1 -> "THIRD_PERSON_BACK";
            case 2 -> "THIRD_PERSON_FRONT";
            default -> "UNKNOWN(" + view + ")";
        };
    }

    private static void drawCrystalGlow(ResourceLocation crystalMask, Palette palette, double time,
        boolean shaderPackActive) {
        WandCrystalMaskTexture.Mask mask = WandCrystalMaskTexture.bind(crystalMask);
        if (mask == null) {
            return;
        }
        double pulse = 0.5 + 0.5 * Math.sin(time * 3.6);
        float baseAlpha = shaderPackActive ? 0.85F : 0.34F;
        float pulseAlpha = shaderPackActive ? (float) (0.65 + pulse * 0.3) : (float) (0.18 + pulse * 0.14);
        if (ShaderPackCompatibility.isCurrentShaderPack("bsl")) {
            baseAlpha *= BSL_CRYSTAL_GLOW_SCALE;
            pulseAlpha *= BSL_CRYSTAL_GLOW_SCALE;
        }
        drawCrystalMaskOnAllFaces(mask, palette.red(), palette.green(), palette.blue(), baseAlpha);
        drawCrystalMaskOnAllFaces(mask, palette.fadeRed(), palette.fadeGreen(), palette.fadeBlue(), pulseAlpha);
    }

    private static void drawCrystalMaskOnAllFaces(WandCrystalMaskTexture.Mask mask, float red, float green, float blue,
        float alpha) {
        GL11.glColor4f(red, green, blue, alpha);
        // Use the same geometry routine which just rendered the wand. A hand-built shell creates internal walls at
        // the mask boundary and exposes them as a seam where the crystal joins the rest of the item.
        ItemRenderer
            .renderItemIn2D(Tessellator.instance, 1, 0, 0, 1, mask.width(), mask.height(), (float) ITEM_THICKNESS);
    }

    private static void renderParticleHelix(Minecraft minecraft, SpellElement element, double time, Palette palette,
        Profile profile, Matrix4f itemMatrix, double itemScale, boolean shaderPackActive) {
        if (element == SpellElement.NECROMANCY) {
            minecraft.getTextureManager()
                .bindTexture(VANILLA_PARTICLES);
        } else {
            minecraft.getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
        }
        renderParticleTrail(element, time, palette, profile, itemMatrix, itemScale, false, 1, 1);

        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        if (shaderPackActive) {
            renderParticleTrail(
                element,
                time,
                palette,
                profile,
                itemMatrix,
                itemScale,
                true,
                SHADER_EMISSIVE_OUTER_SCALE,
                SHADER_EMISSIVE_OUTER_ALPHA);
            renderParticleTrail(
                element,
                time,
                palette,
                profile,
                itemMatrix,
                itemScale,
                true,
                SHADER_EMISSIVE_CORE_SCALE,
                SHADER_EMISSIVE_CORE_ALPHA);
        } else {
            renderParticleTrail(
                element,
                time,
                palette,
                profile,
                itemMatrix,
                itemScale,
                true,
                VANILLA_EMISSIVE_SCALE,
                VANILLA_EMISSIVE_ALPHA);
        }

        GL11.glColorMask(false, false, false, false);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, PARTICLE_CORE_DEPTH_ALPHA_THRESHOLD);
        // Match the lightning renderer: only the visually solid current particle records depth. Letting every
        // translucent trail sample write depth produces hard, incorrectly sorted holes in shader water.
        renderParticleTrail(element, time, palette, profile, itemMatrix, itemScale, true, 1, 1);
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
    }

    private static void renderParticleTrail(SpellElement element, double time, Palette palette, Profile profile,
        Matrix4f itemMatrix, double itemScale, boolean emissivePass, double emissiveScale, float emissiveAlpha) {
        double axis = Math.toRadians(profile.axis() + 45);
        double axisX = Math.cos(axis);
        double axisY = Math.sin(axis);
        double radialX = axisY;
        double radialY = -axisX;
        double movementDirection = profile.speed() < 0 ? -1 : 1;
        int segmentCount = Math.max(2, profile.count());
        for (int trail = TRAIL_SAMPLES; trail >= 0; trail--) {
            if (emissivePass && trail != 0) {
                continue;
            }
            if (!emissivePass && (element == SpellElement.EARTH || element == SpellElement.FIRE
                || element == SpellElement.NECROMANCY)) {
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            } else {
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            }
            double phaseOffset = -movementDirection * trail * TRAIL_PHASE_STEP;
            float trailAlpha = trailAlpha(trail);
            double trailSize = 0.72 + trailAlpha * 0.28;
            for (int segment = 0; segment < segmentCount; segment++) {
                double progress = (double) segment / (segmentCount - 1);
                double angle = time * profile.speed() + Math.toRadians(profile.phase())
                    + progress * Math.PI * 2 * profile.turns()
                    + phaseOffset;
                double along = -profile.length() * 0.5 + progress * profile.length();
                double radial = Math.cos(angle) * profile.radius();
                double depthPhase = Math.sin(angle);
                double x = anchorX(profile) + axisX * along + radialX * radial;
                double y = anchorY(profile) + axisY * along + radialY * radial;
                double z = ITEM_MID_DEPTH + profile.z() + depthPhase * profile.depth();
                float alpha = (float) (profile.backAlpha()
                    + (profile.frontAlpha() - profile.backAlpha()) * (depthPhase + 1) * 0.5) * trailAlpha;
                double size = profile.size() * (1 + profile.nearScale() * depthPhase) * trailSize;
                drawElementParticle(
                    element,
                    segment,
                    trail,
                    angle,
                    itemMatrix,
                    itemScale,
                    x,
                    y,
                    z,
                    size * (emissivePass ? emissiveScale : 1),
                    palette,
                    alpha * (emissivePass ? emissiveAlpha : 1),
                    emissivePass);
            }
        }
    }

    private static float trailAlpha(int trail) {
        if (trail <= 0) {
            return 1;
        }
        double progress = Math.min(1, (double) trail / TRAIL_SAMPLES);
        return (float) (TRAIL_END_ALPHA + (1 - TRAIL_END_ALPHA) * (1 - Math.pow(progress, TRAIL_FADE_EXPONENT)));
    }

    private static void drawElementParticle(SpellElement element, int segment, int trail, double angle,
        Matrix4f itemMatrix, double itemScale, double x, double y, double z, double size, Palette palette, float alpha,
        boolean emissive) {
        switch (element) {
            case EARTH -> drawBillboardIcon(
                ReadySpellParticles.leafIcon(segment * 7),
                itemMatrix,
                itemScale,
                x,
                y,
                z,
                size * 0.82,
                angle * 0.55,
                emissive ? palette.fadeRed() : leafRed(segment),
                emissive ? palette.fadeGreen() : leafGreen(segment),
                emissive ? palette.fadeBlue() : 0.1F,
                alpha);
            case FIRE -> drawBillboardIcon(
                ReadySpellParticles.flameIcon(segment, STABLE_FLAME_FRAME),
                itemMatrix,
                itemScale,
                x,
                y,
                z,
                size * 0.92,
                0,
                1,
                1,
                1,
                alpha);
            case ICE -> drawBillboardIcon(
                ReadySpellParticles.snowIcon(segment + trail),
                itemMatrix,
                itemScale,
                x,
                y,
                z,
                size * 0.8,
                angle * 0.35,
                palette.fadeRed(),
                palette.fadeGreen(),
                palette.fadeBlue(),
                alpha);
            case NECROMANCY -> drawBillboardParticle(
                STABLE_UNDEAD_TEXTURE_INDEX,
                itemMatrix,
                itemScale,
                x,
                y,
                z,
                size * 0.88,
                angle * 0.3,
                emissive ? palette.fadeRed() : palette.red(),
                emissive ? palette.fadeGreen() : palette.green(),
                emissive ? palette.fadeBlue() : palette.blue(),
                alpha);
            default -> drawBillboardIcon(
                ReadySpellParticles.sparkleIcon(STABLE_SPARKLE_FRAME),
                itemMatrix,
                itemScale,
                x,
                y,
                z,
                size,
                angle,
                emissive ? palette.fadeRed() : palette.red(),
                emissive ? palette.fadeGreen() : palette.green(),
                emissive ? palette.fadeBlue() : palette.blue(),
                alpha);
        }
    }

    private static float leafRed(int segment) {
        return 0.1F + 0.3F * deterministicUnit(segment * 17 + 3);
    }

    private static float leafGreen(int segment) {
        return 0.5F + 0.3F * deterministicUnit(segment * 29 + 11);
    }

    private static float deterministicUnit(double value) {
        double raw = Math.sin(value * 12.9898 + 78.233) * 43758.5453;
        return (float) (raw - Math.floor(raw));
    }

    private static void renderLightningHelix(double time, Profile profile, Matrix4f itemMatrix, double itemScale) {
        int pointCount = Math.max(28, profile.count() * 4);
        double axis = Math.toRadians(profile.axis() + 45);
        double axisX = Math.cos(axis);
        double axisY = Math.sin(axis);
        double radialX = axisY;
        double radialY = -axisX;
        double crackleFrame = Math.floor(time * 22);
        List<Vec3> points = new ArrayList<>(pointCount);
        for (int point = 0; point < pointCount; point++) {
            double progress = (double) point / (pointCount - 1);
            double angle = time * profile.speed() + Math.toRadians(profile.phase())
                + progress * Math.PI * 2 * profile.turns();
            double along = -profile.length() * 0.5 + progress * profile.length();
            double endFade = Math.sin(progress * Math.PI);
            double radialJitter = electricalNoise(point * 3 + crackleFrame * 7) * profile.size() * 0.22 * endFade;
            double alongJitter = electricalNoise(point * 5 + crackleFrame * 11) * profile.size() * 0.12 * endFade;
            double depthJitter = electricalNoise(point * 7 + crackleFrame * 13) * profile.size() * 0.2 * endFade;
            double radial = Math.cos(angle) * profile.radius() + radialJitter;
            double depthPhase = Math.sin(angle);
            double x = anchorX(profile) + axisX * (along + alongJitter) + radialX * radial;
            double y = anchorY(profile) + axisY * (along + alongJitter) + radialY * radial;
            double z = ITEM_MID_DEPTH + profile.z() + depthPhase * profile.depth() + depthJitter;
            Vec3 eyePoint = toEye(itemMatrix, x, y, z);
            if (eyePoint != null) {
                points.add(eyePoint);
            }
        }
        if (points.size() < 2) {
            return;
        }

        List<List<Vec3>> sections = ClientConfig.enableLightningReadyEffectGaps ? splitLightningPath(points)
            : Collections.singletonList(points);
        List<LightningTree> trees = createLightningTrees(sections, time, profile.size() * itemScale);
        RenderLightningArc.bindNeutralTexture();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        double baseWidth = profile.size() * itemScale;
        drawLightningHierarchy(sections, trees, baseWidth * 0.1, 0.2F, 0.6F, 1, 0.3F);
        drawLightningHierarchy(sections, trees, baseWidth * 0.06, 0.6F, 0.8F, 1, 0.65F);
        drawLightningHierarchy(sections, trees, baseWidth * 0.025, 1, 1, 1, 1);
        writeLightningDepth(sections, trees, baseWidth * 0.025);
        GL11.glPopMatrix();
    }

    private static void writeLightningDepth(List<List<Vec3>> sections, List<LightningTree> trees, double halfWidth) {
        GL11.glColorMask(false, false, false, false);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        drawLightningHierarchy(sections, trees, halfWidth, 1, 1, 1, 1);
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
    }

    private static void drawLightningHierarchy(List<List<Vec3>> sections, List<LightningTree> trees, double halfWidth,
        float red, float green, float blue, float alpha) {
        for (List<Vec3> section : sections) {
            RenderLightningArc.drawLayer(section, NO_LIGHTNING_FORKS, halfWidth, red, green, blue, alpha);
        }
        for (LightningTree tree : trees) {
            for (int depth = 0; depth < tree.branches.size(); depth++) {
                double branchWidth = halfWidth * 0.78 * Math.pow(0.62, depth);
                RenderLightningArc
                    .drawForkLayer(tree.branches.get(depth), branchWidth, red, green, blue, alpha * tree.alpha);
            }
        }
    }

    private static List<List<Vec3>> splitLightningPath(List<Vec3> points) {
        List<List<Vec3>> sections = new ArrayList<>(LIGHTNING_GAP_COUNT + 1);
        List<Vec3> current = null;
        int segmentCount = points.size() - 1;
        for (int segment = 0; segment < segmentCount; segment++) {
            double progress = (segment + 0.5) / segmentCount;
            if (isLightningGap(progress)) {
                current = null;
                continue;
            }
            if (current == null) {
                current = new ArrayList<>();
                current.add(points.get(segment));
                sections.add(current);
            }
            current.add(points.get(segment + 1));
        }
        return sections;
    }

    private static boolean isLightningGap(double progress) {
        for (int gap = 0; gap < LIGHTNING_GAP_COUNT; gap++) {
            double centre = (gap + 1.0) / (LIGHTNING_GAP_COUNT + 1.0);
            if (Math.abs(progress - centre) <= LIGHTNING_GAP_HALF_WIDTH) {
                return true;
            }
        }
        return false;
    }

    private static List<LightningTree> createLightningTrees(List<List<Vec3>> sections, double time, double baseSize) {
        List<LightningTree> trees = new ArrayList<>(sections.size() * 2);
        int endpoint = 0;
        for (List<Vec3> section : sections) {
            if (section.size() < 2) {
                continue;
            }
            trees.add(createLightningTree(section, true, endpoint++, time, baseSize));
            trees.add(createLightningTree(section, false, endpoint++, time, baseSize));
        }
        return trees;
    }

    private static LightningTree createLightningTree(List<Vec3> section, boolean start, int endpoint, double time,
        double baseSize) {
        int last = section.size() - 1;
        Vec3 origin = section.get(start ? 0 : last);
        Vec3 neighbour = section.get(start ? 1 : last - 1);
        Vec3 outward = normalized(
            Vec3.createVectorHelper(
                origin.xCoord - neighbour.xCoord,
                origin.yCoord - neighbour.yCoord,
                origin.zCoord - neighbour.zCoord));
        double morphTime = time * LIGHTNING_TREE_MORPH_RATE + endpoint * 0.137;
        double seed = endpoint * 181 + 23;
        Vec3 direction = morphingBranchDirection(outward, seed, morphTime, 2.2);
        double pulse = 0.88 + 0.12 * Math.sin(time * 4.6 + endpoint * 1.73);
        double length = baseSize * 0.4 * pulse;
        int maximumDepth = endpoint % 3 == 0 ? 3 : 2;
        List<List<Vec3[]>> branches = new ArrayList<>(LIGHTNING_BRANCH_DEPTH);
        for (int depth = 0; depth < LIGHTNING_BRANCH_DEPTH; depth++) {
            branches.add(new ArrayList<>());
        }
        growLightningBranch(branches, origin, direction, length, 0, maximumDepth, seed + 41, morphTime);
        float alpha = (float) (0.72 + 0.28 * (0.5 + 0.5 * Math.sin(time * 5.2 + endpoint * 2.11)));
        return new LightningTree(branches, alpha);
    }

    private static void growLightningBranch(List<List<Vec3[]>> branches, Vec3 start, Vec3 direction, double length,
        int depth, int maximumDepth, double seed, double morphTime) {
        Vec3 end = start.addVector(direction.xCoord * length, direction.yCoord * length, direction.zCoord * length);
        branches.get(depth)
            .add(new Vec3[] { start, end });
        if (depth + 1 >= maximumDepth) {
            return;
        }

        Vec3 continuation = morphingBendDirection(direction, seed + 19, morphTime, 0.24);
        growLightningBranch(branches, end, continuation, length * 0.55, depth + 1, maximumDepth, seed + 41, morphTime);
        Vec3 side = morphingBranchDirection(direction, seed + 61, morphTime, 1.35);
        growLightningBranch(branches, end, side, length * 0.42, depth + 1, maximumDepth, seed + 83, morphTime);
    }

    private static double smootherStep(double value) {
        double clamped = Math.max(0, Math.min(1, value));
        return clamped * clamped * clamped * (clamped * (clamped * 6 - 15) + 10);
    }

    private static Vec3 morphingBranchDirection(Vec3 tangent, double seed, double time, double tangentBias) {
        Vec3 random = morphingRandomDirection(seed, time);
        double projection = random.dotProduct(tangent);
        Vec3 perpendicular = Vec3.createVectorHelper(
            random.xCoord - tangent.xCoord * projection,
            random.yCoord - tangent.yCoord * projection,
            random.zCoord - tangent.zCoord * projection);
        if (perpendicular.lengthVector() < 1.0E-6) {
            perpendicular = Vec3.createVectorHelper(-tangent.yCoord, tangent.xCoord, 0);
        }
        perpendicular = normalized(perpendicular);
        return normalized(
            Vec3.createVectorHelper(
                perpendicular.xCoord + tangent.xCoord * tangentBias,
                perpendicular.yCoord + tangent.yCoord * tangentBias,
                perpendicular.zCoord + tangent.zCoord * tangentBias));
    }

    private static Vec3 morphingBendDirection(Vec3 direction, double seed, double time, double amount) {
        Vec3 random = morphingRandomDirection(seed, time);
        return normalized(
            Vec3.createVectorHelper(
                direction.xCoord + random.xCoord * amount,
                direction.yCoord + random.yCoord * amount,
                direction.zCoord + random.zCoord * amount));
    }

    private static Vec3 morphingRandomDirection(double seed, double time) {
        double frame = Math.floor(time);
        double blend = smootherStep(time - frame);
        Vec3 first = randomDirection(seed + frame * 43);
        Vec3 second = randomDirection(seed + (frame + 1) * 43);
        return normalized(
            Vec3.createVectorHelper(
                first.xCoord + (second.xCoord - first.xCoord) * blend,
                first.yCoord + (second.yCoord - first.yCoord) * blend,
                first.zCoord + (second.zCoord - first.zCoord) * blend));
    }

    private static Vec3 randomDirection(double seed) {
        return normalized(
            Vec3.createVectorHelper(
                electricalNoise(seed * 3 + 1),
                electricalNoise(seed * 5 + 2),
                electricalNoise(seed * 7 + 3)));
    }

    private static Vec3 normalized(Vec3 vector) {
        double length = vector.lengthVector();
        return length < 1.0E-6 ? Vec3.createVectorHelper(1, 0, 0)
            : Vec3.createVectorHelper(vector.xCoord / length, vector.yCoord / length, vector.zCoord / length);
    }

    private static double electricalNoise(double value) {
        double raw = Math.sin(value * 12.9898 + 78.233) * 43758.5453;
        return (raw - Math.floor(raw)) * 2 - 1;
    }

    private static void drawBillboardIcon(IIcon icon, Matrix4f itemMatrix, double itemScale, double x, double y,
        double z, double size, double rotation, float red, float green, float blue, float alpha) {
        if (icon == null) {
            return;
        }
        Vec3 eye = toEye(itemMatrix, x, y, z);
        if (eye == null) {
            return;
        }
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glTranslated(eye.xCoord, eye.yCoord, eye.zCoord);
        drawIcon(icon, 0, 0, 0, size * itemScale, rotation, red, green, blue, alpha);
        GL11.glPopMatrix();
    }

    private static void drawBillboardParticle(int textureIndex, Matrix4f itemMatrix, double itemScale, double x,
        double y, double z, double size, double rotation, float red, float green, float blue, float alpha) {
        Vec3 eye = toEye(itemMatrix, x, y, z);
        if (eye == null) {
            return;
        }
        double minU = (double) (textureIndex % 16) / 16;
        double minV = (double) (textureIndex / 16) / 16;
        double maxU = minU + 0.0624375;
        double maxV = minV + 0.0624375;
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glTranslated(eye.xCoord, eye.yCoord, eye.zCoord);
        drawRegion(0, 0, 0, size * itemScale, rotation, minU, minV, maxU, maxV, red, green, blue, alpha);
        GL11.glPopMatrix();
    }

    private static void drawIcon(IIcon icon, double x, double y, double z, double size, double rotation, float red,
        float green, float blue, float alpha) {
        if (icon == null) {
            return;
        }
        double halfSize = size * 0.5;
        GL11.glColor4f(red, green, blue, alpha);
        double cosine = Math.cos(rotation);
        double sine = Math.sin(rotation);
        double firstX = -halfSize * cosine + halfSize * sine;
        double firstY = -halfSize * sine - halfSize * cosine;
        double secondX = halfSize * cosine + halfSize * sine;
        double secondY = halfSize * sine - halfSize * cosine;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(0xF000F0);
        tessellator.addVertexWithUV(x + firstX, y + firstY, z, icon.getMinU(), icon.getMaxV());
        tessellator.addVertexWithUV(x + secondX, y + secondY, z, icon.getMaxU(), icon.getMaxV());
        tessellator.addVertexWithUV(x - firstX, y - firstY, z, icon.getMaxU(), icon.getMinV());
        tessellator.addVertexWithUV(x - secondX, y - secondY, z, icon.getMinU(), icon.getMinV());
        tessellator.draw();
    }

    private static void drawRegion(double x, double y, double z, double size, double rotation, double minU, double minV,
        double maxU, double maxV, float red, float green, float blue, float alpha) {
        double halfSize = size * 0.5;
        GL11.glColor4f(red, green, blue, alpha);
        double cosine = Math.cos(rotation);
        double sine = Math.sin(rotation);
        double firstX = -halfSize * cosine + halfSize * sine;
        double firstY = -halfSize * sine - halfSize * cosine;
        double secondX = halfSize * cosine + halfSize * sine;
        double secondY = halfSize * sine - halfSize * cosine;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(0xF000F0);
        tessellator.addVertexWithUV(x + firstX, y + firstY, z, minU, maxV);
        tessellator.addVertexWithUV(x + secondX, y + secondY, z, maxU, maxV);
        tessellator.addVertexWithUV(x - firstX, y - firstY, z, maxU, minV);
        tessellator.addVertexWithUV(x - secondX, y - secondY, z, minU, minV);
        tessellator.draw();
    }

    private static Vec3 toEye(Matrix4f itemMatrix, double x, double y, double z) {
        Vector4f eye = Matrix4f.transform(itemMatrix, new Vector4f((float) x, (float) y, (float) z, 1), null);
        if (Math.abs(eye.w) < 1.0E-6F) {
            return null;
        }
        double inverseW = 1 / eye.w;
        return Vec3.createVectorHelper(eye.x * inverseW, eye.y * inverseW, eye.z * inverseW);
    }

    private static Vec3 crystalCentre(Profile profile) {
        return Vec3.createVectorHelper(anchorX(profile), anchorY(profile), ITEM_MID_DEPTH + profile.z());
    }

    /** Horizontal CAD offset transformed back through the preview's -45 degree upright rotation. */
    private static double anchorX(Profile profile) {
        return CRYSTAL_X + (profile.x() - profile.y()) * INVERSE_SQRT_TWO;
    }

    /** Vertical CAD offset transformed back through the preview's -45 degree upright rotation. */
    private static double anchorY(Profile profile) {
        return CRYSTAL_Y + (profile.x() + profile.y()) * INVERSE_SQRT_TWO;
    }

    private static Matrix4f currentModelView() {
        FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, buffer);
        buffer.rewind();
        Matrix4f matrix = new Matrix4f();
        matrix.load(buffer);
        return matrix;
    }

    private static double itemScale(Matrix4f matrix) {
        double xScale = Math.sqrt(matrix.m00 * matrix.m00 + matrix.m01 * matrix.m01 + matrix.m02 * matrix.m02);
        double yScale = Math.sqrt(matrix.m10 * matrix.m10 + matrix.m11 * matrix.m11 + matrix.m12 * matrix.m12);
        return (xScale + yScale) * 0.5;
    }

    private static boolean matchesCurrentView(Minecraft minecraft, ItemRenderType type) {
        return minecraft.gameSettings.thirdPersonView == 0 ? type == ItemRenderType.EQUIPPED_FIRST_PERSON
            : type == ItemRenderType.EQUIPPED;
    }

    private static ResourceLocation crystalMask(IIcon icon) {
        if (icon == null || icon.getIconName() == null
            || icon.getIconName()
                .isEmpty()) {
            return null;
        }
        String iconName = icon.getIconName();
        int separator = iconName.indexOf(':');
        String domain = separator < 0 ? UralteZauber.MODID : iconName.substring(0, separator);
        String path = separator < 0 ? iconName : iconName.substring(separator + 1);
        return new ResourceLocation(domain, "textures/items/" + path + "_mask.png");
    }

    private static SpellDefinition resolveReadySpell(EntityPlayer player, ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            return null;
        }
        int capacity = wand.getManaCapacity(stack);
        int slotCount = wand.getSpellSlotCount(stack);
        if (capacity <= 0 || slotCount <= 0) {
            return null;
        }
        int selectedSlot = WandData.getSelectedSlot(stack, slotCount);
        ResourceLocation spellId = WandData.getSelectedSpell(stack, slotCount);
        if (WandData.EMPTY_SPELL.equals(spellId)) {
            return null;
        }
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null || !SpellCastSource.WAND.isEnabledFor(definition)
            || definition.getTier()
                .ordinal()
                > wand.getTier(stack)
                    .ordinal()
            || WandData.getCooldown(stack, slotCount, selectedSlot) > 0) {
            return null;
        }
        int cost = ResolvedSpellProfile.resolve(definition, wand.getSpellModifiers(stack))
            .getManaCost();
        return player.capabilities.isCreativeMode || WandData.getMana(stack, capacity) >= cost ? definition : null;
    }

    private static final class LightningTree {

        private final List<List<Vec3[]>> branches;
        private final float alpha;

        private LightningTree(List<List<Vec3[]>> branches, float alpha) {
            this.branches = branches;
            this.alpha = alpha;
        }
    }

    private WandReadyEffects() {}
}
