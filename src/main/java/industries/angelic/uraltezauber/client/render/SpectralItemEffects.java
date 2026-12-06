package industries.angelic.uraltezauber.client.render;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.util.vector.Matrix4f;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.particle.FrostAxeEffects;
import industries.angelic.uraltezauber.client.particle.SpectralSwordTrailEffects;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.enchantment.ImbuementType;
import industries.angelic.uraltezauber.common.enchantment.ImbuementWeapons;
import industries.angelic.uraltezauber.common.enchantment.ItemImbuementData;
import industries.angelic.uraltezauber.common.enchantment.ModEnchantments;
import industries.angelic.uraltezauber.common.item.ModItems;

/** Shader-safe spectral-item slabs and glow, plus the sword's sparse full-blade movement trail. */
@SideOnly(Side.CLIENT)
public final class SpectralItemEffects {

    private static final SpectralItemEffects INSTANCE = new SpectralItemEffects();
    private static final float ITEM_THICKNESS = 0.0625F;
    private static final double ITEM_MID_DEPTH = -ITEM_THICKNESS * 0.5;
    /** The Light Sword's and Light Bow's glow: Lys gold, then the same towards white. */
    private static final float LIGHT_RED = 1, LIGHT_GREEN = 0.9F, LIGHT_BLUE = 0.03F, LIGHT_GLOW_RED = 1,
        LIGHT_GLOW_GREEN = 0.95F, LIGHT_GLOW_BLUE = 0.56F;
    private static final RenderProfile SWORD_PROFILE = new RenderProfile(
        new String[] { ".............###", "............####", "...........#####", "..........#####.",
            ".........#####..", "........#####...", "..##...#####....", "..###.#####.....", "...#######......",
            "...######.......", "....####........", "...######.......", "..###.####......", "####....##......",
            "###.............", "###............." },
        true,
        LIGHT_RED,
        LIGHT_GREEN,
        LIGHT_BLUE,
        LIGHT_GLOW_RED,
        LIGHT_GLOW_GREEN,
        LIGHT_GLOW_BLUE);
    private static final RenderProfile PICKAXE_PROFILE = new RenderProfile(
        new String[] { "................", "................", "......#####.....", ".....#########..",
            "......########..", "..........####..", ".........######.", "........###.###.", ".......###..###.",
            "......###...###.", ".....###....###.", "....###......#..", "...###..........", "..###...........",
            "..##............", "................" },
        false);
    private static final RenderProfile FLAMING_AXE_PROFILE = new RenderProfile(
        new String[] { ".........###.#..", "........#####..#", ".......######.#.", "......#########.",
            "......#######.##", ".....#########.#", ".....##########.", "......#########.", "......########..",
            "......####......", ".....###........", "....####........", "...###..........", "..###...........",
            "..##............", "................" },
        true,
        1,
        0.28F,
        0.03F,
        1,
        0.68F,
        0.12F,
        true);
    private static final RenderProfile FLAMING_SWORD_TRAIL_PROFILE = new RenderProfile(
        SWORD_PROFILE.silhouette,
        true,
        1,
        0.28F,
        0.03F,
        1,
        0.68F,
        0.12F,
        true);
    private static final RenderProfile FROST_AXE_PROFILE = new RenderProfile(
        new String[] { "................", ".........####...", "........#####...", ".......#####....",
            "......#######...", "......########..", "......########..", "......#########.", ".......#######..",
            "......###.#..#..", "....#####.......", "...#####........", "..#####.........", "..###.#.........",
            "..###...........", "................" },
        true,
        0.03F,
        0.55F,
        1,
        0.2F,
        0.85F,
        1,
        false,
        true);
    private static final RenderProfile BOW_STANDBY_PROFILE = new RenderProfile(
        new String[] { "................", "...........####.", "........###....#", "......##...####.",
            ".....#..###..#..", "....#..#....#...", "...#..#....#....", "...#.#....#.....", "..#.#....#......",
            "..#.#...#.......", "..#.#..#........", ".#.#..#.........", ".#.#.#..........", ".#.##...........",
            ".#.#............", "..#............." },
        false,
        LIGHT_RED,
        LIGHT_GREEN,
        LIGHT_BLUE,
        LIGHT_GLOW_RED,
        LIGHT_GLOW_GREEN,
        LIGHT_GLOW_BLUE);
    private static final RenderProfile BOW_PULLING_0_PROFILE = new RenderProfile(
        new String[] { ".#..............", ".##........####.", "..##....###....#", "...##.##...####.",
            "....##..###...#.", "....####.....#..", "...#..##.....#..", "...#.#.##...#...", "..#.#...##.#....",
            "..#.#....###....", "..#.#.....#.....", ".#.#....##......", ".#.#...#........", ".#.#.##.........",
            ".#.##...........", "..#............." },
        false,
        LIGHT_RED,
        LIGHT_GREEN,
        LIGHT_BLUE,
        LIGHT_GLOW_RED,
        LIGHT_GLOW_GREEN,
        LIGHT_GLOW_BLUE);
    private static final RenderProfile BOW_PULLING_1_PROFILE = new RenderProfile(
        new String[] { "................", "..#.........###.", "..##....####...#", "...##.##....###.",
            "....##..####..#.", "....####......#.", "...#..##.....#..", "...#.#.##....#..", "..#.#...##..#...",
            "..#.#....##.#...", "..#.#.....##....", "..#.#.....#.....", ".#.#....##......", ".#.#..##........",
            ".#.###..........", "..#............." },
        false,
        LIGHT_RED,
        LIGHT_GREEN,
        LIGHT_BLUE,
        LIGHT_GLOW_RED,
        LIGHT_GLOW_GREEN,
        LIGHT_GLOW_BLUE);
    private static final RenderProfile BOW_PULLING_2_PROFILE = new RenderProfile(
        new String[] { "................", "................", "...#....#######.", "...##.##.......#",
            "....##..#######.", "....####......#.", "...#..##......#.", "...#.#.##....#..", "..#.#...##...#..",
            "..#.#....##..#..", "..#.#.....##.#..", "..#.#......##...", "..#.#......#....", "..#.#..####.....",
            "..#.###.........", "...#............" },
        false,
        LIGHT_RED,
        LIGHT_GREEN,
        LIGHT_BLUE,
        LIGHT_GLOW_RED,
        LIGHT_GLOW_GREEN,
        LIGHT_GLOW_BLUE);
    private static final RenderProfile FLAME_STANDBY_PROFILE = new RenderProfile(
        new String[] { "..............#.", "...........####.", ".....##########.", "......######.#..",
            ".....#####..#...", "..#.####...#....", "..#####...#.....", "..####...#......", "..###...#.......",
            "..###..#........", "..##..#.........", ".###.#..........", ".##.#...........", ".###............",
            "###.............", "................" },
        false,
        1,
        0.28F,
        0.03F,
        1,
        0.68F,
        0.12F,
        false);
    private static final RenderProfile FLAME_PULLING_0_PROFILE = new RenderProfile(
        new String[] { "..............#.", ".##........####.", ".##..##########.", "...#..######.#..",
            "....######...#..", "..#.####....#...", "..#####.....#...", "..####.#...#....", "..###...##.#....",
            "..###...###.....", "..##.....#......", ".###...##.......", ".##..##.........", ".####...........",
            "###.............", "................" },
        false,
        1,
        0.28F,
        0.03F,
        1,
        0.68F,
        0.12F,
        false);
    private static final RenderProfile FLAME_PULLING_1_PROFILE = new RenderProfile(
        new String[] { "................", "..............#.", "..##.##########.", "..##..#########.",
            "....######....#.", "..#.####.....#..", "..#####......#..", "..####.#....#...", "..###...#...#...",
            "..###....###....", "..##.....###....", "..##.....##.....", "..##...##.......", "..##.##.........",
            ".####...........", "................" },
        false,
        1,
        0.28F,
        0.03F,
        1,
        0.68F,
        0.12F,
        false);
    private static final RenderProfile FLAME_PULLING_2_PROFILE = new RenderProfile(
        new String[] { "................", "................", ".....#####....#.", "...##.#########.",
            "...############.", "..#.####......#.", "..#####.......#.", "..####.#.....#..", "..###...#....#..",
            "..###....#...#..", "...##.....###...", "...##.....###...", "...##.....##....", "...##..###......",
            "..#####.........", "................" },
        false,
        1,
        0.28F,
        0.03F,
        1,
        0.68F,
        0.12F,
        false);
    private static final Vec3[] SWORD_POINTS = { Vec3.createVectorHelper(0.1, 0.9, ITEM_MID_DEPTH),
        Vec3.createVectorHelper(0.3, 0.7, ITEM_MID_DEPTH), Vec3.createVectorHelper(0.5, 0.5, ITEM_MID_DEPTH),
        Vec3.createVectorHelper(0.7, 0.3, ITEM_MID_DEPTH), Vec3.createVectorHelper(0.9, 0.1, ITEM_MID_DEPTH) };
    private static final double MINIMUM_TRAIL_STEP = 0.035;
    private static final double MAXIMUM_TRAIL_STEP = 1.5;
    private static final Map<EntityPlayer, TrailState[]> TRAILS = new WeakHashMap<>();
    private static final List<RenderSnapshot> DEFERRED_RENDERS = new ArrayList<>();
    private static final ThreadLocal<Integer> CUSTOM_RENDER_DEPTH = ThreadLocal.withInitial(() -> 0);

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    public static boolean usesCustomRender(ItemStack stack) {
        return profileFor(stack, null) != null;
    }

    public static boolean isShaderPackActive() {
        return ShaderPackCompatibility.isShaderPackActive();
    }

    public static void beginCustomRender(ItemStack stack) {
        if (usesCustomRender(stack)) {
            CUSTOM_RENDER_DEPTH.set(CUSTOM_RENDER_DEPTH.get() + 1);
        }
    }

    public static void endCustomRender(ItemStack stack) {
        if (usesCustomRender(stack)) {
            CUSTOM_RENDER_DEPTH.set(Math.max(0, CUSTOM_RENDER_DEPTH.get() - 1));
        }
    }

    public static boolean suppressesVanillaGlint(ItemStack stack) {
        return usesCustomRender(stack) && CUSTOM_RENDER_DEPTH.get() > 0;
    }

    static boolean needsMatrixCapture(EntityPlayer player) {
        return usesCustomRender(PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND))
            || usesCustomRender(PlayerHandCompat.getItem(player, CastingHand.OFF_HAND))
            || hasFlamingSwordTrail(player, PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND))
            || hasFlamingSwordTrail(player, PlayerHandCompat.getItem(player, CastingHand.OFF_HAND));
    }

    public static void renderAfterItem(EntityPlayer player, ItemStack stack, int pass, ItemRenderType type) {
        if (player == null || pass != 0
            || type != ItemRenderType.EQUIPPED && type != ItemRenderType.EQUIPPED_FIRST_PERSON) {
            return;
        }
        IIcon icon = player.getItemIcon(stack, pass);
        RenderProfile profile = profileFor(stack, icon);
        boolean flamingSwordTrail = hasFlamingSwordTrail(player, stack);
        if (icon == null || profile == null && !flamingSwordTrail) {
            return;
        }
        if (profile != null) {
            if (type == ItemRenderType.EQUIPPED) {
                captureDeferredRender(player, icon, profile);
            } else {
                renderImmediateItem(icon, profile, ShaderPackCompatibility.isShaderPackActive());
            }
        }
        RenderProfile trailProfile = flamingSwordTrail ? FLAMING_SWORD_TRAIL_PROFILE : profile;
        if (trailProfile != null && trailProfile.hasMovementTrail) {
            updateTrail(player, stack, type, trailProfile);
        }
    }

    private static boolean hasFlamingSwordTrail(EntityPlayer player, ItemStack stack) {
        return player != null && player.worldObj != null
            && ModEnchantments.flamingWeapon != null
            && ImbuementWeapons.isSword(stack)
            && ItemImbuementData.isActive(
                stack,
                ImbuementType.FLAMING_WEAPON,
                player.getUniqueID(),
                player.worldObj.getTotalWorldTime());
    }

    @SubscribeEvent
    public void renderVanillaDeferredItems(RenderWorldLastEvent event) {
        if (!ShaderPackCompatibility.isShaderPackActive()) {
            renderDeferredWorldItems(false);
        }
    }

    /** Called from Angelica immediately before its final composite, while the real world depth is still attached. */
    public static void renderAngelicaDeferredItems() {
        if (ShaderPackCompatibility.isShaderPackActive()) {
            renderDeferredWorldItems(true);
        }
    }

    public static boolean hasDeferredWorldItems() {
        return !DEFERRED_RENDERS.isEmpty();
    }

    private static void renderDeferredWorldItems(boolean shaders) {
        if (DEFERRED_RENDERS.isEmpty()) {
            return;
        }
        List<RenderSnapshot> snapshots = new ArrayList<>(DEFERRED_RENDERS);
        DEFERRED_RENDERS.clear();
        renderDeferredSnapshots(snapshots, shaders);
    }

    private static RenderProfile profileFor(ItemStack stack, IIcon icon) {
        if (stack == null) {
            return null;
        }
        if (stack.getItem() == ModItems.SPECTRAL_SWORD) {
            return SWORD_PROFILE;
        }
        if (stack.getItem() == ModItems.SPECTRAL_PICKAXE) {
            return PICKAXE_PROFILE;
        }
        if (stack.getItem() == ModItems.FLAMING_AXE) {
            return FLAMING_AXE_PROFILE;
        }
        if (stack.getItem() == ModItems.FROST_AXE) {
            return FROST_AXE_PROFILE;
        }
        if (stack.getItem() == ModItems.FLAMECATCHER) {
            String name = icon == null ? "" : icon.getIconName();
            if (name.endsWith("pulling_0")) return FLAME_PULLING_0_PROFILE;
            if (name.endsWith("pulling_1")) return FLAME_PULLING_1_PROFILE;
            if (name.endsWith("pulling_2")) return FLAME_PULLING_2_PROFILE;
            return FLAME_STANDBY_PROFILE;
        }
        if (stack.getItem() != ModItems.SPECTRAL_BOW || icon == null) {
            return stack.getItem() == ModItems.SPECTRAL_BOW ? BOW_STANDBY_PROFILE : null;
        }
        String iconName = icon.getIconName();
        if (iconName.endsWith("spectral_bow_pulling_0")) {
            return BOW_PULLING_0_PROFILE;
        }
        if (iconName.endsWith("spectral_bow_pulling_1")) {
            return BOW_PULLING_1_PROFILE;
        }
        return iconName.endsWith("spectral_bow_pulling_2") ? BOW_PULLING_2_PROFILE : BOW_STANDBY_PROFILE;
    }

    private static void captureDeferredRender(EntityPlayer player, IIcon icon, RenderProfile profile) {
        if (DEFERRED_RENDERS.size() >= 128) {
            DEFERRED_RENDERS.clear();
        }
        Matrix4f modelView = currentMatrix(GL11.GL_MODELVIEW_MATRIX);
        Matrix4f projection = currentMatrix(GL11.GL_PROJECTION_MATRIX);
        PassState pass = PassState.capture();
        if (!pass.isCameraPass(projection)) {
            return;
        }
        DEFERRED_RENDERS.add(new RenderSnapshot(icon, profile, modelView, projection));
    }

    private static void renderImmediateItem(IIcon icon, RenderProfile profile, boolean shaders) {
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            prepareTranslucentRender();
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationItemsTexture);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            drawItemSlab(icon, profile, 1, 1, 1, 1);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            drawGlowLayers(icon, profile, shaders);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static void renderDeferredSnapshots(List<RenderSnapshot> snapshots, boolean shaders) {
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        int matrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            prepareTranslucentRender();
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationItemsTexture);
            for (RenderSnapshot snapshot : snapshots) {
                GL11.glMatrixMode(GL11.GL_PROJECTION);
                GL11.glPushMatrix();
                loadMatrix(snapshot.projection);
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
                GL11.glPushMatrix();
                loadMatrix(snapshot.modelView);

                OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
                drawItemSlab(snapshot.icon, snapshot.profile, 1, 1, 1, 1);
                OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
                drawGlowLayers(snapshot.icon, snapshot.profile, shaders);

                GL11.glPopMatrix();
                GL11.glMatrixMode(GL11.GL_PROJECTION);
                GL11.glPopMatrix();
            }
        } finally {
            GL11.glMatrixMode(matrixMode);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static void prepareTranslucentRender() {
        GL11.glColorMask(true, true, true, true);
        GL11.glDisable(GL11.GL_LIGHTING);
        // Only the empty texels go: under a shader pack they would still write the slab's surface, and the pack
        // shades the whole square as glass
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.004F);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
    }

    private static void drawGlowLayers(IIcon icon, RenderProfile profile, boolean shaders) {
        drawItemSlab(
            icon,
            profile,
            profile.glowOneRed,
            profile.glowOneGreen,
            profile.glowOneBlue,
            shaders ? 0.72F : 0.34F);
        drawItemSlab(
            icon,
            profile,
            profile.glowTwoRed,
            profile.glowTwoGreen,
            profile.glowTwoBlue,
            shaders ? 0.58F : 0.22F);
    }

    private static void drawItemSlab(IIcon icon, RenderProfile profile, float red, float green, float blue,
        float alpha) {
        GL11.glColor4f(red, green, blue, alpha);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(0xF000F0);
        tessellator.setNormal(0, 0, 1);
        tessellator.addVertexWithUV(0, 0, 0, icon.getMaxU(), icon.getMaxV());
        tessellator.addVertexWithUV(1, 0, 0, icon.getMinU(), icon.getMaxV());
        tessellator.addVertexWithUV(1, 1, 0, icon.getMinU(), icon.getMinV());
        tessellator.addVertexWithUV(0, 1, 0, icon.getMaxU(), icon.getMinV());
        tessellator.setNormal(0, 0, -1);
        tessellator.addVertexWithUV(0, 1, -ITEM_THICKNESS, icon.getMaxU(), icon.getMinV());
        tessellator.addVertexWithUV(1, 1, -ITEM_THICKNESS, icon.getMinU(), icon.getMinV());
        tessellator.addVertexWithUV(1, 0, -ITEM_THICKNESS, icon.getMinU(), icon.getMaxV());
        tessellator.addVertexWithUV(0, 0, -ITEM_THICKNESS, icon.getMaxU(), icon.getMaxV());
        drawSilhouetteEdges(tessellator, icon, profile);
        tessellator.draw();
    }

    /** Adds only alpha-boundary walls, avoiding vanilla's visible grid of per-row and per-column slice walls. */
    private static void drawSilhouetteEdges(Tessellator tessellator, IIcon icon, RenderProfile profile) {
        for (int pixelY = 0; pixelY < profile.textureSize; pixelY++) {
            for (int pixelX = 0; pixelX < profile.textureSize; pixelX++) {
                if (!profile.isOpaque(pixelX, pixelY)) {
                    continue;
                }
                double lowX = 1 - (pixelX + 1D) / profile.textureSize;
                double highX = 1 - pixelX / (double) profile.textureSize;
                double lowY = 1 - (pixelY + 1D) / profile.textureSize;
                double highY = 1 - pixelY / (double) profile.textureSize;
                double textureU = icon.getMinU()
                    + (icon.getMaxU() - icon.getMinU()) * (pixelX + 0.5) / profile.textureSize;
                double textureV = icon.getMinV()
                    + (icon.getMaxV() - icon.getMinV()) * (pixelY + 0.5) / profile.textureSize;
                if (!profile.isOpaque(pixelX - 1, pixelY)) {
                    addEdge(tessellator, highX, lowY, highX, highY, textureU, textureV);
                }
                if (!profile.isOpaque(pixelX + 1, pixelY)) {
                    addEdge(tessellator, lowX, highY, lowX, lowY, textureU, textureV);
                }
                if (!profile.isOpaque(pixelX, pixelY - 1)) {
                    addEdge(tessellator, lowX, highY, highX, highY, textureU, textureV);
                }
                if (!profile.isOpaque(pixelX, pixelY + 1)) {
                    addEdge(tessellator, highX, lowY, lowX, lowY, textureU, textureV);
                }
            }
        }
    }

    private static void addEdge(Tessellator tessellator, double x1, double y1, double x2, double y2, double textureU,
        double textureV) {
        tessellator.addVertexWithUV(x1, y1, 0, textureU, textureV);
        tessellator.addVertexWithUV(x2, y2, 0, textureU, textureV);
        tessellator.addVertexWithUV(x2, y2, -ITEM_THICKNESS, textureU, textureV);
        tessellator.addVertexWithUV(x1, y1, -ITEM_THICKNESS, textureU, textureV);
    }

    private static void updateTrail(EntityPlayer player, ItemStack stack, ItemRenderType type, RenderProfile profile) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (player != minecraft.thePlayer || !matchesCurrentView(minecraft, type)) {
            return;
        }
        CastingHand hand = WandCastingAnimations.renderedHand(player, stack);
        if (hand == null) {
            return;
        }
        Vec3[] positions = renderedSwordPoints(player, type);
        if (positions == null) {
            return;
        }

        TrailState[] states = TRAILS.computeIfAbsent(player, ignored -> new TrailState[CastingHand.values().length]);
        int handIndex = hand.getNetworkId();
        TrailState state = states[handIndex];
        if (state == null || state.profile != profile) {
            state = new TrailState(profile);
            states[handIndex] = state;
        }
        int tick = player.ticksExisted;
        if (state.positions != null && tick > state.tick && tick - state.tick <= 2 && tick % 2 == 0) {
            spawnSparseTrail(player, state.positions, positions, tick, profile);
        }
        if (tick > state.tick) {
            state.tick = tick;
            state.positions = positions;
        }
    }

    private static Vec3[] renderedSwordPoints(EntityPlayer player, ItemRenderType type) {
        Vec3[] positions = new Vec3[SWORD_POINTS.length];
        for (int point = 0; point < SWORD_POINTS.length; point++) {
            positions[point] = WandCastingDiagnostics.currentItemPositionToWorld(player, type, SWORD_POINTS[point]);
            if (positions[point] == null) {
                return null;
            }
        }
        return positions;
    }

    private static void spawnSparseTrail(EntityPlayer player, Vec3[] previous, Vec3[] current, int tick,
        RenderProfile profile) {
        int firstPoint = Math.floorMod(tick / 2, current.length);
        for (int offset = 0; offset < current.length; offset++) {
            int point = (firstPoint + offset) % current.length;
            double distance = previous[point].distanceTo(current[point]);
            if (distance >= MINIMUM_TRAIL_STEP && distance <= MAXIMUM_TRAIL_STEP) {
                double progress = 0.25 + player.worldObj.rand.nextDouble() * 0.5;
                Vec3 position = Vec3.createVectorHelper(
                    previous[point].xCoord + (current[point].xCoord - previous[point].xCoord) * progress,
                    previous[point].yCoord + (current[point].yCoord - previous[point].yCoord) * progress,
                    previous[point].zCoord + (current[point].zCoord - previous[point].zCoord) * progress);
                if (profile.flameTrail) {
                    player.worldObj
                        .spawnParticle("flame", position.xCoord, position.yCoord, position.zCoord, 0, 0.01, 0);
                } else if (profile.frostTrail) {
                    FrostAxeEffects.spawnTrail(player.worldObj, position);
                } else {
                    SpectralSwordTrailEffects.spawn(player.worldObj, position);
                }
                return;
            }
        }
    }

    private static boolean matchesCurrentView(Minecraft minecraft, ItemRenderType type) {
        return minecraft.gameSettings.thirdPersonView == 0 ? type == ItemRenderType.EQUIPPED_FIRST_PERSON
            : type == ItemRenderType.EQUIPPED;
    }

    private static Matrix4f currentMatrix(int matrix) {
        FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(matrix, buffer);
        buffer.rewind();
        Matrix4f result = new Matrix4f();
        result.load(buffer);
        return result;
    }

    private static void loadMatrix(Matrix4f matrix) {
        FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
        matrix.store(buffer);
        buffer.flip();
        GL11.glLoadMatrix(buffer);
    }

    private static final class TrailState {

        private final RenderProfile profile;
        private int tick = Integer.MIN_VALUE;
        private Vec3[] positions;

        private TrailState(RenderProfile profile) {
            this.profile = profile;
        }
    }

    private static final class RenderSnapshot {

        private final IIcon icon;
        private final RenderProfile profile;
        private final Matrix4f modelView;
        private final Matrix4f projection;

        private RenderSnapshot(IIcon icon, RenderProfile profile, Matrix4f modelView, Matrix4f projection) {
            this.icon = icon;
            this.profile = profile;
            this.modelView = modelView;
            this.projection = projection;
        }
    }

    private static final class RenderProfile {

        private final String[] silhouette;
        private final int textureSize;
        private final boolean hasMovementTrail;
        private final boolean flameTrail;
        private final boolean frostTrail;
        private final float glowOneRed;
        private final float glowOneGreen;
        private final float glowOneBlue;
        private final float glowTwoRed;
        private final float glowTwoGreen;
        private final float glowTwoBlue;

        private RenderProfile(String[] silhouette, boolean hasMovementTrail) {
            // Raum's violet, then the same towards white: the spectral items are Raum's
            this(silhouette, hasMovementTrail, 0.53F, 0.39F, 0.78F, 0.79F, 0.73F, 0.9F, false, false);
        }

        private RenderProfile(String[] silhouette, boolean hasMovementTrail, float glowOneRed, float glowOneGreen,
            float glowOneBlue, float glowTwoRed, float glowTwoGreen, float glowTwoBlue) {
            this(
                silhouette,
                hasMovementTrail,
                glowOneRed,
                glowOneGreen,
                glowOneBlue,
                glowTwoRed,
                glowTwoGreen,
                glowTwoBlue,
                false,
                false);
        }

        private RenderProfile(String[] silhouette, boolean hasMovementTrail, float glowOneRed, float glowOneGreen,
            float glowOneBlue, float glowTwoRed, float glowTwoGreen, float glowTwoBlue, boolean flameTrail) {
            this(
                silhouette,
                hasMovementTrail,
                glowOneRed,
                glowOneGreen,
                glowOneBlue,
                glowTwoRed,
                glowTwoGreen,
                glowTwoBlue,
                flameTrail,
                false);
        }

        private RenderProfile(String[] silhouette, boolean hasMovementTrail, float glowOneRed, float glowOneGreen,
            float glowOneBlue, float glowTwoRed, float glowTwoGreen, float glowTwoBlue, boolean flameTrail,
            boolean frostTrail) {
            this.silhouette = silhouette;
            this.textureSize = silhouette.length;
            this.hasMovementTrail = hasMovementTrail;
            this.flameTrail = flameTrail;
            this.frostTrail = frostTrail;
            this.glowOneRed = glowOneRed;
            this.glowOneGreen = glowOneGreen;
            this.glowOneBlue = glowOneBlue;
            this.glowTwoRed = glowTwoRed;
            this.glowTwoGreen = glowTwoGreen;
            this.glowTwoBlue = glowTwoBlue;
        }

        private boolean isOpaque(int x, int y) {
            return x >= 0 && x < textureSize && y >= 0 && y < textureSize && silhouette[y].charAt(x) == '#';
        }
    }

    private static final class PassState {

        private final int x;
        private final int y;
        private final int width;
        private final int height;

        private PassState(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        private static PassState capture() {
            IntBuffer viewport = BufferUtils.createIntBuffer(4);
            GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
            return new PassState(viewport.get(0), viewport.get(1), viewport.get(2), viewport.get(3));
        }

        private boolean isCameraPass(Matrix4f projection) {
            Minecraft minecraft = Minecraft.getMinecraft();
            return width == minecraft.displayWidth && height == minecraft.displayHeight
                && Math.abs(projection.m23 + 1) < 0.01F;
        }
    }

    private SpectralItemEffects() {}
}
