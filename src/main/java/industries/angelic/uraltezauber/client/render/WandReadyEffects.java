package industries.angelic.uraltezauber.client.render;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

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

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector4f;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.client.particle.MagicMissileEffects;
import industries.angelic.uraltezauber.client.particle.ReadySpellParticles;
import industries.angelic.uraltezauber.client.particle.ReadySpellParticles.Palette;
import industries.angelic.uraltezauber.client.render.WandHelixTuning.Profile;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.item.WizardArmourEventHandler;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.config.ClientConfig;
import industries.angelic.uraltezauber.config.ClientConfig.LightningReadyEffectMode;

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
    private static final float BSL_CRYSTAL_GLOW_SCALE = 0.52F;
    private static final int LIGHTNING_BRANCH_DEPTH = 3;
    private static final int LIGHTNING_GAP_COUNT = 3;
    private static final double LIGHTNING_GAP_HALF_WIDTH = 0.0275;
    private static final double LIGHTNING_TREE_MORPH_RATE = 3.2;
    private static final int LIGHTNING_CORONA_ARC_COUNT = 3;
    private static final double LIGHTNING_CORONA_CYCLE_RATE = 13.3;
    private static final double LIGHTNING_CORONA_FADE_IN = 0.1;
    private static final double LIGHTNING_CORONA_FADE_OUT_START = 0.68;
    private static final int LIGHTNING_SPARK_MAX_AGE = 3;
    private static final int LIGHTNING_SPARK_ANIMATION_FRAMES = 4;
    private static final double LIGHTNING_SPARK_TICKS_PER_SECOND = 20;
    private static final long LIGHTNING_SPARK_SEED_MULTIPLIER = 0x9E3779B97F4A7C15L;
    private static final double READINESS_FADE_OUT_PER_SECOND = 7.5;
    private static final double SPELL_SWITCH_TRANSITION_SECONDS = 0.32;
    private static final double MAX_VISUAL_DELTA_SECONDS = 0.05;
    private static final java.nio.FloatBuffer CONSTANT_COLOUR = org.lwjgl.BufferUtils.createFloatBuffer(4);
    private static final double DEPTH_WRITE_READINESS_THRESHOLD = 0.18;
    private static final List<Vec3[]> NO_LIGHTNING_FORKS = Collections.emptyList();
    private static final int[] lastGeometryLogTick = { Integer.MIN_VALUE, Integer.MIN_VALUE };
    private static final ReadyVisualState[] readyVisualStates = { new ReadyVisualState(), new ReadyVisualState() };

    public static void renderAfterWand(EntityPlayer player, ItemStack renderedStack, int pass, ItemRenderType type) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!ClientConfig.enableWandReadyEffects || player == null
            || player != minecraft.thePlayer
            || industries.angelic.uraltezauber.client.input.WandBlockUse.tapping(player)
            || WandHelixPreview.isEnabled()
            || LightningWandTipCad.isEnabled()
            || renderedStack == null
            || pass != 0
            || !matchesCurrentView(minecraft, type)) {
            return;
        }
        CastingHand hand = WandCastingAnimations.renderedHand(player, renderedStack);
        if (hand == null) {
            return;
        }
        if (FirstPersonLightningRootEffects.isActive(player, hand)) {
            return;
        }
        ItemStack heldStack = PlayerHandCompat.getItem(player, hand);
        ReadySpellState spellState = resolveReadySpell(player, heldStack);
        Profile profile = WandHelixTuning.shared();
        double time = Minecraft.getSystemTime() / 1000.0;
        ReadyEffectTransition transition = readyVisualStates[hand.ordinal()].update(
            spellState == null ? null : spellState.spell,
            spellState == null ? 0 : spellState.readiness,
            profile.speed(),
            time);
        IIcon wandIcon = player.getItemIcon(renderedStack, pass);
        ResourceLocation mask = crystalMask(wandIcon);
        // A neutral wand's crystal glows in its own colours, and more vividly the further its spell is tuned
        Crystal crystal = heldStack != null && heldStack.getItem() instanceof WandItem wand
            && wand.getElement(heldStack) == null
                ? new Crystal(wandTexture(wandIcon), tuning(player, heldStack, spellState))
                : null;
        renderEffectFrame(minecraft, transition.outgoing, profile, mask, crystal);
        renderEffectFrame(minecraft, transition.current, profile, mask, crystal);
        if (transition.current != null) {
            logGeometry(player, type, hand, transition.current.spell, profile, transition.current.visual.rotationPhase);
        }
    }

    static void renderPreview(Minecraft minecraft, EntityPlayer player, ItemStack stack, IIcon icon) {
        ReadySpellState spellState = resolveReadySpell(player, stack);
        if (spellState == null || icon == null) {
            return;
        }
        SpellDefinition readySpell = spellState.spell;
        Palette palette = SpellColours.palette(readySpell.getId());
        Profile profile = WandHelixTuning.shared();
        double time = Minecraft.getSystemTime() / 1000.0;
        renderCrystalAura(
            minecraft,
            readySpell,
            palette,
            profile,
            ReadyVisualFrame.fullyReady(profile, time),
            crystalMask(icon),
            null);
    }

    private static void renderEffectFrame(Minecraft minecraft, ReadyEffectFrame effect, Profile profile,
        ResourceLocation crystalMask, Crystal crystal) {
        if (effect == null) {
            return;
        }
        renderCrystalAura(
            minecraft,
            effect.spell,
            SpellColours.palette(effect.spell.getId()),
            profile,
            effect.visual,
            crystalMask,
            crystal);
    }

    private static void renderCrystalAura(Minecraft minecraft, SpellDefinition spell, Palette palette, Profile profile,
        ReadyVisualFrame visual, ResourceLocation crystalMask, Crystal crystal) {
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
            if (crystal != null)
                drawNativeCrystal(crystal, crystalMask, visual.effectTime, shaderPackActive, visual.readiness);
            else if (crystalMask != null) {
                drawCrystalGlow(crystalMask, palette, visual.effectTime, shaderPackActive, visual.readiness);
            }

            if (profile.occlusion()) {
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            } else {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            if (spell.getElement() == SpellElement.LIGHTNING) {
                LightningReadyEffectMode mode = ClientConfig.lightningReadyEffectMode;
                if (mode == null || mode == LightningReadyEffectMode.ANIMATED_SPARKS) {
                    renderLightningSparks(minecraft, visual, profile, itemMatrix, itemScale);
                } else if (mode == LightningReadyEffectMode.CRACKLING_CORONA) {
                    renderLightningCorona(visual, profile, itemMatrix, itemScale);
                } else {
                    renderLightningHelix(
                        visual,
                        profile,
                        itemMatrix,
                        itemScale,
                        mode == LightningReadyEffectMode.GAPPED_HELIX);
                }
            } else {
                renderParticleHelix(minecraft, spell.getElement(), visual, palette, profile, itemMatrix, itemScale);
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    /**
     * Recreates a small, deterministic population of the three-tick Spark particles used by Static Aura and Lightning
     * Disc. Rendering the sprites in item-local space keeps them attached to the wand through both hand animation and
     * third-person rendering without spawning duplicate world particles from the item render hook.
     */
    private static void renderLightningSparks(Minecraft minecraft, ReadyVisualFrame visual, Profile profile,
        Matrix4f itemMatrix, double itemScale) {
        try (ShaderPackCompatibility.PhaseScope ignored = ShaderPackCompatibility.enterParticlePhase()) {
            minecraft.getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            double particleTime = visual.effectTime * LIGHTNING_SPARK_TICKS_PER_SECOND;
            long currentTick = (long) Math.floor(particleTime);
            int population = LIGHTNING_SPARK_MAX_AGE + 1;
            int visibleSparks = activeCount(visual.readiness, population);
            double axis = Math.toRadians(profile.axis() + 45);
            double axisX = Math.cos(axis);
            double axisY = Math.sin(axis);
            double radialX = axisY;
            double radialY = -axisX;
            for (int age = visibleSparks - 1; age >= 0; age--) {
                double activation = memberActivation(visual.readiness, population, age);
                if (activation <= 0) {
                    continue;
                }
                long birthTick = currentTick - age;
                Random random = new Random(birthTick * LIGHTNING_SPARK_SEED_MULTIPLIER);
                double angle = random.nextDouble() * Math.PI * 2;
                double along = (random.nextDouble() - 0.5) * profile.length();
                double radial = Math.sqrt(random.nextDouble()) * profile.radius();
                double x = anchorX(profile) + axisX * along + radialX * Math.cos(angle) * radial;
                double y = anchorY(profile) + axisY * along + radialY * Math.cos(angle) * radial;
                double z = ITEM_MID_DEPTH + profile.z() + Math.sin(angle) * profile.depth();
                double size = profile.size() * (0.9 + random.nextDouble() * 0.5);
                int variant = random.nextInt();
                int frame = Math.min(
                    age * LIGHTNING_SPARK_ANIMATION_FRAMES / LIGHTNING_SPARK_MAX_AGE,
                    LIGHTNING_SPARK_ANIMATION_FRAMES - 1);
                drawBillboardIcon(
                    MagicMissileEffects.lightningIcon(variant, frame),
                    itemMatrix,
                    itemScale,
                    x,
                    y,
                    z,
                    size,
                    0,
                    1,
                    1,
                    1,
                    (float) (visual.readiness * activation));
            }
        }
    }

    private static void logGeometry(EntityPlayer player, ItemRenderType type, CastingHand hand,
        SpellDefinition readySpell, Profile profile, double rotationPhase) {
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
            double angle = rotationPhase + Math.toRadians(profile.phase()) + progress * Math.PI * 2 * profile.turns();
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
        boolean shaderPackActive, double readiness) {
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
        baseAlpha *= (float) readiness;
        pulseAlpha *= (float) readiness;
        drawCrystalMaskOnAllFaces(mask, palette.red(), palette.green(), palette.blue(), baseAlpha);
        drawCrystalMaskOnAllFaces(mask, palette.fadeRed(), palette.fadeGreen(), palette.fadeBlue(), pulseAlpha);
    }

    /**
     * The crystal in its own colours: deepened towards them, by twice their product with what was drawn, so that it
     * grows more vivid rather than brighter; and a halo of the same colours around it, wider and stronger the heavier
     * the tuning.
     */
    private static void drawNativeCrystal(Crystal crystal, ResourceLocation crystalMask, double time,
        boolean shaderPackActive, double readiness) {
        WandCrystalMaskTexture.Mask colours = WandCrystalMaskTexture.bindColours(crystal.texture, crystalMask);
        if (colours == null) {
            return;
        }
        float vibrance = (float) ((0.3 + 0.7 * crystal.tuning) * readiness);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        // Interpolate each texel towards mid grey, which the doubling multiply leaves unchanged
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL13.GL_COMBINE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_RGB, GL13.GL_INTERPOLATE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_RGB, GL11.GL_TEXTURE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_RGB, GL11.GL_SRC_COLOR);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE1_RGB, GL13.GL_CONSTANT);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND1_RGB, GL11.GL_SRC_COLOR);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE2_RGB, GL13.GL_CONSTANT);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND2_RGB, GL11.GL_SRC_ALPHA);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_ALPHA, GL11.GL_REPLACE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_ALPHA, GL11.GL_TEXTURE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_ALPHA, GL11.GL_SRC_ALPHA);
        CONSTANT_COLOUR.clear();
        CONSTANT_COLOUR.put(new float[] { 0.5F, 0.5F, 0.5F, vibrance })
            .flip();
        GL11.glTexEnv(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_COLOR, CONSTANT_COLOUR);
        GL11.glBlendFunc(GL11.GL_DST_COLOR, GL11.GL_SRC_COLOR);
        drawCrystalMaskOnAllFaces(colours, 1, 1, 1, 1);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);

        GL11.glDisable(GL11.GL_ALPHA_TEST);
        drawHalo(crystal, crystalMask, time, shaderPackActive, readiness);
    }

    /** A soft bloom of the crystal's colours past its edges: tight and faint untuned, broad and strong when heavy. */
    private static void drawHalo(Crystal crystal, ResourceLocation crystalMask, double time, boolean shaderPackActive,
        double readiness) {
        WandCrystalMaskTexture.Halo halo = WandCrystalMaskTexture.bindHalo(crystal.texture, crystalMask);
        if (halo == null) {
            return;
        }
        double pulse = 0.5 + 0.5 * Math.sin(time * 3.6), heavy = crystal.tuning * crystal.tuning;
        float alpha = (float) ((0.12 + 0.55 * heavy + 0.1 * heavy * pulse) * readiness * (shaderPackActive ? 1.6 : 1));
        double grow = 0.4 + 0.3 * crystal.tuning;
        double cx = (halo.minX + halo.maxX) / 2, cy = (halo.minY + halo.maxY) / 2,
            hx = (halo.maxX - halo.minX) / 2 * grow, hy = (halo.maxY - halo.minY) / 2 * grow;
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glColor4f(1, 1, 1, Math.min(1, alpha));
        Tessellator t = Tessellator.instance;
        // On both faces of the flat item, just off its surface; the item's own space mirrors the texture
        for (double z : new double[] { 0.002, -ITEM_THICKNESS - 0.002 }) {
            t.startDrawingQuads();
            t.addVertexWithUV(cx - hx, cy - hy, z, 1, 1);
            t.addVertexWithUV(cx + hx, cy - hy, z, 0, 1);
            t.addVertexWithUV(cx + hx, cy + hy, z, 0, 0);
            t.addVertexWithUV(cx - hx, cy + hy, z, 1, 0);
            t.draw();
        }
    }

    /** The texture a wand's icon was stitched from. */
    private static ResourceLocation wandTexture(IIcon icon) {
        if (icon == null) return null;
        String name = WandSprites.source(icon);
        int separator = name.indexOf(':');
        String domain = separator < 0 ? "minecraft" : name.substring(0, separator);
        return new ResourceLocation(domain, "textures/items/" + name.substring(separator + 1) + ".png");
    }

    /** How far the wand's dial is turned for the shown channelled spell, 0 for any other spell. */
    private static double tuning(EntityPlayer player, ItemStack wand, ReadySpellState state) {
        if (state == null) return 0;
        ResourceLocation spell = state.spell.getId();
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile = industries.angelic.uraltezauber.common.magic.ChanneledSpells
            .get(spell);
        if (profile == null) return 0;
        if (spell.equals(industries.angelic.uraltezauber.client.input.ChannelControls.spell()))
            return profile.shaping(industries.angelic.uraltezauber.client.input.ChannelControls.notch());
        return profile.shaping(industries.angelic.uraltezauber.common.magic.WandShapes.of(wand, spell));
    }

    /** A neutral wand's crystal, and how far its spell is tuned. */
    private static final class Crystal {

        private final ResourceLocation texture;
        private final double tuning;

        private Crystal(ResourceLocation texture, double tuning) {
            this.texture = texture;
            this.tuning = tuning;
        }
    }

    private static void drawCrystalMaskOnAllFaces(WandCrystalMaskTexture.Mask mask, float red, float green, float blue,
        float alpha) {
        GL11.glColor4f(red, green, blue, alpha);
        // Use the same geometry routine which just rendered the wand. A hand-built shell creates internal walls at
        // the mask boundary and exposes them as a seam where the crystal joins the rest of the item.
        ItemRenderer
            .renderItemIn2D(Tessellator.instance, 1, 0, 0, 1, mask.width(), mask.height(), (float) ITEM_THICKNESS);
    }

    private static void renderParticleHelix(Minecraft minecraft, SpellElement element, ReadyVisualFrame visual,
        Palette palette, Profile profile, Matrix4f itemMatrix, double itemScale) {
        // These sprites are particles, not shaded hand materials. In particular, the alpha-blended fire, leaf and
        // necromancy trails have no additive core pass to mask incorrect hand lighting. Keep the whole helix in the
        // same scoped shader phase as the electric sparks, restoring the hand phase before rendering the item again.
        try (ShaderPackCompatibility.PhaseScope ignored = ShaderPackCompatibility.enterParticlePhase()) {
            renderParticleHelixInParticlePhase(minecraft, element, visual, palette, profile, itemMatrix, itemScale);
        }
    }

    private static void renderParticleHelixInParticlePhase(Minecraft minecraft, SpellElement element,
        ReadyVisualFrame visual, Palette palette, Profile profile, Matrix4f itemMatrix, double itemScale) {
        if (element == SpellElement.NECROMANCY) {
            minecraft.getTextureManager()
                .bindTexture(VANILLA_PARTICLES);
        } else {
            minecraft.getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
        }
        renderParticleTrail(element, visual, palette, profile, itemMatrix, itemScale, false, 1, 1);

        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        // The particle shader phase now supplies correct lighting. Keep the same subtle head highlight as vanilla;
        // the old shader-only outer/core boosts overexpose the head relative to its otherwise correctly lit trail.
        renderParticleTrail(
            element,
            visual,
            palette,
            profile,
            itemMatrix,
            itemScale,
            true,
            VANILLA_EMISSIVE_SCALE,
            VANILLA_EMISSIVE_ALPHA);

        if (visual.readiness >= DEPTH_WRITE_READINESS_THRESHOLD) {
            GL11.glColorMask(false, false, false, false);
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, PARTICLE_CORE_DEPTH_ALPHA_THRESHOLD);
            // Match the lightning renderer: only the visually solid current particle records depth. Letting every
            // translucent trail sample write depth produces hard, incorrectly sorted holes in shader water.
            renderParticleTrail(element, visual, palette, profile, itemMatrix, itemScale, true, 1, 1);
            GL11.glColorMask(true, true, true, true);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
        }
    }

    private static void renderParticleTrail(SpellElement element, ReadyVisualFrame visual, Palette palette,
        Profile profile, Matrix4f itemMatrix, double itemScale, boolean emissivePass, double emissiveScale,
        float emissiveAlpha) {
        // Additive base sprites accumulate brightness across the entire helix in shader packs, washing out
        // sorcery, healing and ice. Composite their colour normally, retaining only the separate head highlight
        // as additive. Preserve the established additive appearance when no shader pack is active.
        boolean alphaBlended = !emissivePass && (element == SpellElement.EARTH || element == SpellElement.FIRE
            || element == SpellElement.NECROMANCY
            || ShaderPackCompatibility.isShaderPackActive());
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, alphaBlended ? GL11.GL_ONE_MINUS_SRC_ALPHA : GL11.GL_ONE);
        double axis = Math.toRadians(profile.axis() + 45);
        double axisX = Math.cos(axis);
        double axisY = Math.sin(axis);
        double radialX = axisY;
        double radialY = -axisX;
        double movementDirection = profile.speed() < 0 ? -1 : 1;
        int segmentCount = Math.max(1, profile.count());
        int visibleSegments = activeCount(visual.readiness, segmentCount);
        int fullTrailCount = TRAIL_SAMPLES + 1;
        int visibleTrails = activeCount(visual.readiness, fullTrailCount);
        for (int trail = visibleTrails - 1; trail >= 0; trail--) {
            if (emissivePass && trail != 0) {
                continue;
            }
            double phaseOffset = -movementDirection * trail * TRAIL_PHASE_STEP;
            double trailActivation = memberActivation(visual.readiness, fullTrailCount, trail);
            float trailAlpha = trailAlpha(trail) * (float) trailActivation;
            double trailSize = 0.72 + trailAlpha * 0.28;
            for (int ordinal = 0; ordinal < visibleSegments; ordinal++) {
                int segment = distributedIndex(ordinal, segmentCount);
                double segmentActivation = memberActivation(visual.readiness, segmentCount, ordinal);
                double progress = segmentCount == 1 ? 0.5 : (double) segment / (segmentCount - 1);
                double angle = visual.rotationPhase + Math.toRadians(profile.phase())
                    + progress * Math.PI * 2 * profile.turns()
                    + phaseOffset;
                double along = -profile.length() * 0.5 + progress * profile.length();
                double radial = Math.cos(angle) * profile.radius();
                double depthPhase = Math.sin(angle);
                double x = anchorX(profile) + axisX * along + radialX * radial;
                double y = anchorY(profile) + axisY * along + radialY * radial;
                double z = ITEM_MID_DEPTH + profile.z() + depthPhase * profile.depth();
                float alpha = (float) (profile.backAlpha()
                    + (profile.frontAlpha() - profile.backAlpha()) * (depthPhase + 1) * 0.5) * trailAlpha
                    * (float) (visual.readiness * segmentActivation);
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

    private static int activeCount(double readiness, int fullCount) {
        if (fullCount <= 0) {
            return 0;
        }
        return Math.min(fullCount, (int) Math.floor(clamp01(readiness) * fullCount) + 1);
    }

    private static double memberActivation(double readiness, int fullCount, int ordinal) {
        return clamp01(clamp01(readiness) * fullCount - ordinal);
    }

    private static int distributedIndex(int ordinal, int count) {
        if (count <= 1) {
            return 0;
        }
        int step = Math.max(1, (int) Math.round(count * 0.6180339887498948));
        while (greatestCommonDivisor(step, count) != 1) {
            step++;
        }
        return Math.floorMod(count / 2 + ordinal * step, count);
    }

    private static int greatestCommonDivisor(int first, int second) {
        int left = Math.abs(first);
        int right = Math.abs(second);
        while (right != 0) {
            int remainder = left % right;
            left = right;
            right = remainder;
        }
        return left;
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

    /**
     * Experimental mode inspired by practical high-voltage corona: several independently timed, stable crackles form
     * an irregular three-dimensional cage around the crystal, then collapse before their geometry is regenerated.
     */
    private static void renderLightningCorona(ReadyVisualFrame visual, Profile profile, Matrix4f itemMatrix,
        double itemScale) {
        List<LightningCoronaArc> arcs = new ArrayList<>(LIGHTNING_CORONA_ARC_COUNT);
        double cycleTime = visual.coronaPhase;
        int visibleArcs = activeCount(visual.readiness, LIGHTNING_CORONA_ARC_COUNT);
        for (int arcIndex = 0; arcIndex < visibleArcs; arcIndex++) {
            double localTime = cycleTime + arcIndex * 0.6180339887498948;
            long cycle = (long) Math.floor(localTime);
            double age = localTime - Math.floor(localTime);
            double activation = memberActivation(visual.readiness, LIGHTNING_CORONA_ARC_COUNT, arcIndex);
            double alpha = lightningCoronaEnvelope(age) * visual.readiness * activation;
            if (alpha <= 0.001) {
                continue;
            }
            long seed = cycle * 0x9E3779B97F4A7C15L ^ (long) (arcIndex + 1) * 0xBF58476D1CE4E5B9L;
            LightningCoronaArc arc = createLightningCoronaArc(
                new Random(seed),
                arcIndex,
                profile,
                itemMatrix,
                (float) alpha);
            if (arc != null) {
                arcs.add(arc);
            }
        }
        if (arcs.isEmpty()) {
            return;
        }

        RenderLightningArc.bindNeutralTexture();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        double baseWidth = profile.size() * itemScale;
        // Shells in Eldorn's electric colour and its glow, as the cast's own arcs are
        float[] electric = SpellColours.electric(), glow = electricGlow();
        drawLightningCorona(arcs, baseWidth * 0.09, electric[0], electric[1], electric[2], 0.28F);
        drawLightningCorona(arcs, baseWidth * 0.052, glow[0], glow[1], glow[2], 0.68F);
        drawLightningCorona(arcs, baseWidth * 0.021, 0.92F, 1, 1, 1);
        writeLightningCoronaDepth(arcs, baseWidth * 0.021);
        GL11.glPopMatrix();
    }

    private static double lightningCoronaEnvelope(double age) {
        if (age < LIGHTNING_CORONA_FADE_IN) {
            return smootherStep(age / LIGHTNING_CORONA_FADE_IN);
        }
        if (age > LIGHTNING_CORONA_FADE_OUT_START) {
            return 1 - smootherStep((age - LIGHTNING_CORONA_FADE_OUT_START) / (1 - LIGHTNING_CORONA_FADE_OUT_START));
        }
        double flicker = 0.82 + 0.18 * Math.sin(age * Math.PI * 18);
        return Math.max(0.55, flicker);
    }

    private static LightningCoronaArc createLightningCoronaArc(Random random, int arcIndex, Profile profile,
        Matrix4f itemMatrix, float alpha) {
        double centerX = anchorX(profile);
        double centerY = anchorY(profile);
        double centerZ = ITEM_MID_DEPTH + profile.z();
        double radiusXY = Math.max(profile.radius() * 1.15, profile.length() * 1.25);
        double radiusZ = Math.max(profile.depth() * 1.45, radiusXY * 0.52);

        Vec3 planeNormal = randomDirection(random);
        Vec3 reference = Math.abs(planeNormal.yCoord) > 0.82 ? Vec3.createVectorHelper(1, 0, 0)
            : Vec3.createVectorHelper(0, 1, 0);
        Vec3 firstAxis = normalized(crossProduct(planeNormal, reference));
        Vec3 secondAxis = normalized(crossProduct(planeNormal, firstAxis));
        double startAngle = random.nextDouble() * Math.PI * 2;
        double direction = random.nextBoolean() ? 1 : -1;
        double span = direction * (1.35 + random.nextDouble() * 2.8);
        double wavePhase = random.nextDouble() * Math.PI * 2;
        double waveFrequency = 1.5 + random.nextDouble() * 2.5;
        boolean coreConnected = arcIndex % 3 != 2;
        int pointCount = 11 + random.nextInt(7);
        List<Vec3> localPoints = new ArrayList<>(pointCount);
        List<Vec3> eyePoints = new ArrayList<>(pointCount);
        for (int point = 0; point < pointCount; point++) {
            double progress = (double) point / (pointCount - 1);
            double angle = startAngle + span * progress;
            double cosine = Math.cos(angle);
            double sine = Math.sin(angle);
            double wave = Math.sin(progress * Math.PI * 2 * waveFrequency + wavePhase) * 0.22;
            double radialNoise = 0.84 + 0.22 * Math.sin(progress * Math.PI * (3 + arcIndex % 3) + wavePhase)
                + (random.nextDouble() - 0.5) * 0.1;
            double coreRamp = coreConnected ? smootherStep(Math.min(1, progress * 3.5)) : 1;
            Vec3 shell = Vec3.createVectorHelper(
                firstAxis.xCoord * cosine + secondAxis.xCoord * sine + planeNormal.xCoord * wave,
                firstAxis.yCoord * cosine + secondAxis.yCoord * sine + planeNormal.yCoord * wave,
                firstAxis.zCoord * cosine + secondAxis.zCoord * sine + planeNormal.zCoord * wave);
            double jitter = point == 0 || point == pointCount - 1 ? 0 : radiusXY * 0.035;
            Vec3 local = Vec3.createVectorHelper(
                centerX + shell.xCoord * radiusXY * radialNoise * coreRamp + (random.nextDouble() - 0.5) * jitter,
                centerY + shell.yCoord * radiusXY * radialNoise * coreRamp + (random.nextDouble() - 0.5) * jitter,
                centerZ + shell.zCoord * radiusZ * radialNoise * coreRamp + (random.nextDouble() - 0.5) * jitter);
            Vec3 eye = toEye(itemMatrix, local.xCoord, local.yCoord, local.zCoord);
            if (eye == null) {
                return null;
            }
            localPoints.add(local);
            eyePoints.add(eye);
        }

        List<Vec3[]> branches = createLightningCoronaBranches(
            random,
            localPoints,
            eyePoints,
            itemMatrix,
            Vec3.createVectorHelper(centerX, centerY, centerZ),
            radiusXY);
        return new LightningCoronaArc(eyePoints, branches, alpha);
    }

    private static List<Vec3[]> createLightningCoronaBranches(Random random, List<Vec3> localPoints,
        List<Vec3> eyePoints, Matrix4f itemMatrix, Vec3 center, double radius) {
        List<Vec3[]> branches = new ArrayList<>();
        int branchCount = 2 + random.nextInt(3);
        for (int branch = 0; branch < branchCount; branch++) {
            int point = 2 + random.nextInt(localPoints.size() - 4);
            Vec3 localStart = localPoints.get(point);
            Vec3 outward = normalized(
                Vec3.createVectorHelper(
                    localStart.xCoord - center.xCoord,
                    localStart.yCoord - center.yCoord,
                    localStart.zCoord - center.zCoord));
            Vec3 randomBend = randomDirection(random);
            Vec3 direction = normalized(
                Vec3.createVectorHelper(
                    outward.xCoord * 0.72 + randomBend.xCoord,
                    outward.yCoord * 0.72 + randomBend.yCoord,
                    outward.zCoord * 0.72 + randomBend.zCoord));
            double length = radius * (0.18 + random.nextDouble() * 0.24);
            Vec3 localMiddle = localStart.addVector(
                direction.xCoord * length * 0.58,
                direction.yCoord * length * 0.58,
                direction.zCoord * length * 0.58);
            Vec3 continuationBend = randomDirection(random);
            Vec3 continuation = normalized(
                Vec3.createVectorHelper(
                    direction.xCoord + continuationBend.xCoord * 0.36,
                    direction.yCoord + continuationBend.yCoord * 0.36,
                    direction.zCoord + continuationBend.zCoord * 0.36));
            Vec3 localEnd = localMiddle.addVector(
                continuation.xCoord * length * 0.42,
                continuation.yCoord * length * 0.42,
                continuation.zCoord * length * 0.42);
            Vec3 eyeMiddle = toEye(itemMatrix, localMiddle.xCoord, localMiddle.yCoord, localMiddle.zCoord);
            Vec3 eyeEnd = toEye(itemMatrix, localEnd.xCoord, localEnd.yCoord, localEnd.zCoord);
            if (eyeMiddle == null || eyeEnd == null) {
                continue;
            }
            branches.add(new Vec3[] { eyePoints.get(point), eyeMiddle });
            branches.add(new Vec3[] { eyeMiddle, eyeEnd });

            if (random.nextDouble() < 0.72) {
                Vec3 forkBend = randomDirection(random);
                Vec3 forkDirection = normalized(
                    Vec3.createVectorHelper(
                        direction.xCoord * 0.35 + forkBend.xCoord,
                        direction.yCoord * 0.35 + forkBend.yCoord,
                        direction.zCoord * 0.35 + forkBend.zCoord));
                Vec3 localFork = localMiddle.addVector(
                    forkDirection.xCoord * length * 0.46,
                    forkDirection.yCoord * length * 0.46,
                    forkDirection.zCoord * length * 0.46);
                Vec3 eyeFork = toEye(itemMatrix, localFork.xCoord, localFork.yCoord, localFork.zCoord);
                if (eyeFork != null) {
                    branches.add(new Vec3[] { eyeMiddle, eyeFork });
                }
            }
        }
        return branches;
    }

    private static void drawLightningCorona(List<LightningCoronaArc> arcs, double halfWidth, float red, float green,
        float blue, float alpha) {
        for (LightningCoronaArc arc : arcs) {
            RenderLightningArc
                .drawLayer(arc.points, NO_LIGHTNING_FORKS, halfWidth, red, green, blue, alpha * arc.alpha);
            RenderLightningArc.drawForkLayer(arc.branches, halfWidth * 0.68, red, green, blue, alpha * arc.alpha);
        }
    }

    private static void writeLightningCoronaDepth(List<LightningCoronaArc> arcs, double halfWidth) {
        GL11.glColorMask(false, false, false, false);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        for (LightningCoronaArc arc : arcs) {
            if (arc.alpha < 0.35F) {
                continue;
            }
            RenderLightningArc.drawLayer(arc.points, NO_LIGHTNING_FORKS, halfWidth, 1, 1, 1, 1);
            RenderLightningArc.drawForkLayer(arc.branches, halfWidth * 0.68, 1, 1, 1, 1);
        }
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
    }

    private static Vec3 crossProduct(Vec3 first, Vec3 second) {
        return Vec3.createVectorHelper(
            first.yCoord * second.zCoord - first.zCoord * second.yCoord,
            first.zCoord * second.xCoord - first.xCoord * second.zCoord,
            first.xCoord * second.yCoord - first.yCoord * second.xCoord);
    }

    private static Vec3 randomDirection(Random random) {
        Vec3 direction;
        do {
            direction = Vec3.createVectorHelper(
                random.nextDouble() * 2 - 1,
                random.nextDouble() * 2 - 1,
                random.nextDouble() * 2 - 1);
        } while (direction.lengthVector() < 0.1);
        return normalized(direction);
    }

    private static void renderLightningHelix(ReadyVisualFrame visual, Profile profile, Matrix4f itemMatrix,
        double itemScale, boolean gapped) {
        int pointCount = Math.max(28, profile.count() * 4);
        double axis = Math.toRadians(profile.axis() + 45);
        double axisX = Math.cos(axis);
        double axisY = Math.sin(axis);
        double radialX = axisY;
        double radialY = -axisX;
        double crackleFrame = Math.floor(visual.effectTime * 22);
        List<Vec3> points = new ArrayList<>(pointCount);
        for (int point = 0; point < pointCount; point++) {
            double progress = (double) point / (pointCount - 1);
            double angle = visual.rotationPhase + Math.toRadians(profile.phase())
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

        List<List<Vec3>> sections = gapped ? splitLightningPath(points) : Collections.singletonList(points);
        List<LightningTree> trees = createLightningTrees(sections, visual.effectTime, profile.size() * itemScale);
        RenderLightningArc.bindNeutralTexture();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        double baseWidth = profile.size() * itemScale;
        float readiness = (float) visual.readiness;
        float[] electric = SpellColours.electric(), glow = electricGlow();
        drawLightningHierarchy(
            sections,
            trees,
            baseWidth * 0.1,
            electric[0],
            electric[1],
            electric[2],
            0.3F * readiness);
        drawLightningHierarchy(sections, trees, baseWidth * 0.06, glow[0], glow[1], glow[2], 0.65F * readiness);
        drawLightningHierarchy(sections, trees, baseWidth * 0.025, 1, 1, 1, readiness);
        if (visual.readiness >= DEPTH_WRITE_READINESS_THRESHOLD) {
            writeLightningDepth(sections, trees, baseWidth * 0.025);
        }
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
        double clamped = clamp01(value);
        return clamped * clamped * clamped * (clamped * (clamped * 6 - 15) + 10);
    }

    private static double clamp01(double value) {
        return Math.max(0, Math.min(1, value));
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
        // The caster is a world-rendered body when possession moves the camera away, even in first person.
        boolean ownFirstPerson = minecraft.gameSettings.thirdPersonView == 0
            && !industries.angelic.uraltezauber.common.spell.Possession.active(minecraft.thePlayer);
        return ownFirstPerson ? type == ItemRenderType.EQUIPPED_FIRST_PERSON : type == ItemRenderType.EQUIPPED;
    }

    private static ResourceLocation crystalMask(IIcon icon) {
        if (icon == null || icon.getIconName() == null
            || icon.getIconName()
                .isEmpty()) {
            return null;
        }
        String iconName = WandSprites.source(icon);
        int separator = iconName.indexOf(':');
        String domain = separator < 0 ? UralteZauber.MODID : iconName.substring(0, separator);
        String path = separator < 0 ? iconName : iconName.substring(separator + 1);
        return new ResourceLocation(domain, "textures/items/" + path + "_mask.png");
    }

    private static ReadySpellState resolveReadySpell(EntityPlayer player, ItemStack stack) {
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
        if (definition != null && SpellCastSource.WAND.isEnabledFor(definition)
            && industries.angelic.uraltezauber.common.magic.ChanneledSpells.isChanneled(spellId)) {
            // A spell beyond the mage's outflux is not ready, however long they wait
            if (!industries.angelic.uraltezauber.common.magic.ChanneledSpells.canForm(player, spellId)) return null;
            return new ReadySpellState(definition, channeledReadiness(player, stack, slotCount, selectedSlot, spellId));
        }
        if (definition == null || !SpellCastSource.WAND.isEnabledFor(definition)
            || definition.getTier()
                .ordinal()
                > wand.getTier(stack)
                    .ordinal()) {
            return null;
        }
        if (player.capabilities.isCreativeMode) {
            return new ReadySpellState(definition, 1);
        }

        ResolvedSpellProfile resolved = ResolvedSpellProfile.resolve(
            definition,
            wand.getSpellModifiers(stack)
                .combine(WizardArmourEventHandler.modifiersFor(player, definition.getElement())));
        int remainingCooldown = WandData.getCooldown(stack, slotCount, selectedSlot);
        int maximumCooldown = WandData.getMaximumCooldown(stack, slotCount, selectedSlot);
        double cooldownReadiness = 1;
        if (remainingCooldown > 0) {
            if (maximumCooldown <= 0) {
                maximumCooldown = Math.max(remainingCooldown, resolved.getCooldownTicks());
            }
            double interpolatedRemaining = Math
                .max(0, remainingCooldown - clamp01(WandCastingDiagnostics.renderPartialTicks()));
            cooldownReadiness = maximumCooldown <= 0 ? 1 : clamp01(1 - interpolatedRemaining / maximumCooldown);
        }

        int cost = resolved.getManaCost();
        double manaReadiness = cost <= 0 ? 1 : clamp01((double) WandData.getMana(stack, capacity) / cost);
        return new ReadySpellState(definition, Math.min(cooldownReadiness, manaReadiness));
    }

    /**
     * A channelled spell draws on its caster, not the wand: it is ready whenever its cooldown has passed. Its effect
     * is calm at the tap defaults and grows, with more and longer trails, the further the spell is tuned.
     */
    private static double channeledReadiness(EntityPlayer player, ItemStack stack, int slotCount, int selectedSlot,
        ResourceLocation spellId) {
        int remaining = WandData.getCooldown(stack, slotCount, selectedSlot);
        int maximum = WandData.getMaximumCooldown(stack, slotCount, selectedSlot);
        double cooldown = remaining <= 0 || player.capabilities.isCreativeMode ? 1
            : maximum <= 0 ? 0 : clamp01(1 - (double) remaining / maximum);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        double tuning = definition == null ? 0 : tuning(player, stack, new ReadySpellState(definition, 1));
        return cooldown * (0.6 + 0.4 * tuning);
    }

    private static final class ReadySpellState {

        private final SpellDefinition spell;
        private final double readiness;

        private ReadySpellState(SpellDefinition spell, double readiness) {
            this.spell = spell;
            this.readiness = clamp01(readiness);
        }
    }

    private static final class ReadyVisualState {

        private SpellDefinition currentSpell;
        private ReadyEffectTrack outgoing;
        private double displayedReadiness;
        private double rotationPhase;
        private double effectTime;
        private double coronaPhase;
        private double transitionProgress = 1;
        private double lastTime = Double.NaN;

        private ReadyEffectTransition update(SpellDefinition requestedSpell, double targetReadiness, double fullSpeed,
            double time) {
            double target = clamp01(targetReadiness);
            if (!Double.isFinite(lastTime)) {
                currentSpell = requestedSpell;
                displayedReadiness = target;
                rotationPhase = time * fullSpeed;
                effectTime = time;
                coronaPhase = time * LIGHTNING_CORONA_CYCLE_RATE;
                lastTime = time;
                transitionProgress = requestedSpell == null ? 1 : 0;
                return transitionFrames();
            }

            double delta = Math.max(0, Math.min(MAX_VISUAL_DELTA_SECONDS, time - lastTime));
            lastTime = time;
            boolean spellChanged = hasSpellChanged(requestedSpell);
            if (spellChanged && hasSameElement(requestedSpell)) {
                currentSpell = requestedSpell;
                updateReadiness(target, delta);
                advanceCurrent(delta, fullSpeed, 1);
                outgoing = null;
                transitionProgress = 1;
                return transitionFrames();
            }
            if (spellChanged) {
                beginTransition(requestedSpell, target, fullSpeed, time);
                return transitionFrames();
            }

            updateReadiness(target, delta);
            if (outgoing != null || transitionProgress < 1) {
                transitionProgress = Math.min(1, transitionProgress + delta / SPELL_SWITCH_TRANSITION_SECONDS);
            }
            double currentWeight = smootherStep(transitionProgress);
            double outgoingWeight = 1 - currentWeight;
            advanceCurrent(delta, fullSpeed, currentWeight);
            if (outgoing != null) {
                outgoing.advance(delta, fullSpeed, outgoingWeight);
                if (transitionProgress >= 1) {
                    outgoing = null;
                }
            }
            return transitionFrames();
        }

        private boolean hasSpellChanged(SpellDefinition requestedSpell) {
            if (currentSpell == null || requestedSpell == null) {
                return currentSpell != requestedSpell;
            }
            return !currentSpell.getId()
                .equals(requestedSpell.getId());
        }

        private boolean hasSameElement(SpellDefinition requestedSpell) {
            return currentSpell != null && requestedSpell != null
                && currentSpell.getElement() == requestedSpell.getElement();
        }

        private void beginTransition(SpellDefinition requestedSpell, double target, double fullSpeed, double time) {
            double currentWeight = smootherStep(transitionProgress);
            ReadyEffectTrack previousCurrent = currentSpell == null ? null
                : new ReadyEffectTrack(currentSpell, snapshot().scaled(currentWeight));
            ReadyEffectTrack previousOutgoing = outgoing == null ? null : outgoing.scaled(1 - currentWeight);
            outgoing = stronger(previousCurrent, previousOutgoing);

            currentSpell = requestedSpell;
            displayedReadiness = target;
            rotationPhase = time * fullSpeed;
            effectTime = time;
            coronaPhase = time * LIGHTNING_CORONA_CYCLE_RATE;
            transitionProgress = 0;
        }

        private static ReadyEffectTrack stronger(ReadyEffectTrack first, ReadyEffectTrack second) {
            if (first == null) {
                return second;
            }
            if (second == null) {
                return first;
            }
            return first.readiness >= second.readiness ? first : second;
        }

        private void updateReadiness(double target, double delta) {
            if (target < displayedReadiness) {
                displayedReadiness = Math.max(target, displayedReadiness - delta * READINESS_FADE_OUT_PER_SECOND);
            } else {
                // The recovery path intentionally mirrors the real cooldown/mana fraction exactly.
                displayedReadiness = target;
            }
        }

        private void advanceCurrent(double delta, double fullSpeed, double transitionWeight) {
            double effectiveReadiness = displayedReadiness * transitionWeight;
            rotationPhase += delta * fullSpeed * effectiveReadiness;
            effectTime += delta * effectiveReadiness;
            coronaPhase += delta * LIGHTNING_CORONA_CYCLE_RATE * effectiveReadiness;
        }

        private ReadyEffectTransition transitionFrames() {
            double currentWeight = smootherStep(transitionProgress);
            ReadyEffectFrame current = currentSpell == null ? null
                : new ReadyEffectFrame(currentSpell, snapshot().scaled(currentWeight));
            ReadyEffectFrame previous = outgoing == null ? null
                : new ReadyEffectFrame(outgoing.spell, outgoing.frame(1 - currentWeight));
            return new ReadyEffectTransition(current, previous);
        }

        private ReadyVisualFrame snapshot() {
            return new ReadyVisualFrame(displayedReadiness, rotationPhase, effectTime, coronaPhase);
        }
    }

    private static final class ReadyEffectTrack {

        private final SpellDefinition spell;
        private double readiness;
        private double rotationPhase;
        private double effectTime;
        private double coronaPhase;

        private ReadyEffectTrack(SpellDefinition spell, ReadyVisualFrame frame) {
            this.spell = spell;
            readiness = frame.readiness;
            rotationPhase = frame.rotationPhase;
            effectTime = frame.effectTime;
            coronaPhase = frame.coronaPhase;
        }

        private void advance(double delta, double fullSpeed, double transitionWeight) {
            double effectiveReadiness = readiness * transitionWeight;
            rotationPhase += delta * fullSpeed * effectiveReadiness;
            effectTime += delta * effectiveReadiness;
            coronaPhase += delta * LIGHTNING_CORONA_CYCLE_RATE * effectiveReadiness;
        }

        private ReadyEffectTrack scaled(double factor) {
            return new ReadyEffectTrack(spell, frame(factor));
        }

        private ReadyVisualFrame frame(double transitionWeight) {
            return new ReadyVisualFrame(readiness * transitionWeight, rotationPhase, effectTime, coronaPhase);
        }
    }

    private static final class ReadyEffectTransition {

        private final ReadyEffectFrame current;
        private final ReadyEffectFrame outgoing;

        private ReadyEffectTransition(ReadyEffectFrame current, ReadyEffectFrame outgoing) {
            this.current = current;
            this.outgoing = outgoing;
        }
    }

    private static final class ReadyEffectFrame {

        private final SpellDefinition spell;
        private final ReadyVisualFrame visual;

        private ReadyEffectFrame(SpellDefinition spell, ReadyVisualFrame visual) {
            this.spell = spell;
            this.visual = visual;
        }
    }

    private static final class ReadyVisualFrame {

        private final double readiness;
        private final double rotationPhase;
        private final double effectTime;
        private final double coronaPhase;

        private ReadyVisualFrame(double readiness, double rotationPhase, double effectTime, double coronaPhase) {
            this.readiness = clamp01(readiness);
            this.rotationPhase = rotationPhase;
            this.effectTime = effectTime;
            this.coronaPhase = coronaPhase;
        }

        private static ReadyVisualFrame fullyReady(Profile profile, double time) {
            return new ReadyVisualFrame(1, time * profile.speed(), time, time * LIGHTNING_CORONA_CYCLE_RATE);
        }

        private ReadyVisualFrame scaled(double factor) {
            return new ReadyVisualFrame(readiness * factor, rotationPhase, effectTime, coronaPhase);
        }
    }

    private static final class LightningTree {

        private final List<List<Vec3[]>> branches;
        private final float alpha;

        private LightningTree(List<List<Vec3[]>> branches, float alpha) {
            this.branches = branches;
            this.alpha = alpha;
        }
    }

    private static final class LightningCoronaArc {

        private final List<Vec3> points;
        private final List<Vec3[]> branches;
        private final float alpha;

        private LightningCoronaArc(List<Vec3> points, List<Vec3[]> branches, float alpha) {
            this.points = points;
            this.branches = branches;
            this.alpha = alpha;
        }
    }

    private WandReadyEffects() {}

    /** Eldorn's electric colour halfway towards white, for the middle shell of a lightning glow. */
    private static float[] electricGlow() {
        float[] electric = SpellColours.electric();
        return new float[] { electric[0] + (1 - electric[0]) * 0.55F, electric[1] + (1 - electric[1]) * 0.55F,
            electric[2] + (1 - electric[2]) * 0.55F };
    }
}
