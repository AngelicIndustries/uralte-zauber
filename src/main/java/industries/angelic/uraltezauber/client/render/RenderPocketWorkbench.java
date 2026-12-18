package industries.angelic.uraltezauber.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.entity.EntityPocketWorkbench;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Hovering Translocators-style grid surrounded by a rotating magical snare. */
public final class RenderPocketWorkbench extends Render implements SoftProjectileRenderPass.Renderer {

    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final float LEVITATION_BASE = 0.12F;
    private static final float LEVITATION_AMPLITUDE = 0.035F;
    private static final float LEVITATION_PERIOD = 70;
    private static final float RING_ROTATION_PER_TICK = 0.8F;
    private static final float RESULT_ALPHA = 0.58F;
    private static final float RING_RADIUS = 1.2F;
    private static final float RING_STROKE_SCALE = 0.65F;
    private static final float SOURCE_SIGIL_RADIUS = 0.94F;
    private static final int RING_MESH_SEGMENTS = 32;
    private static final int RIBBON_SEGMENTS = 36;
    private static final ResourceLocation RING_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/frost_sigil.png");

    private final RenderBlocks blockRenderer = new RenderBlocks();

    public RenderPocketWorkbench() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        // Shader packs can defer blend changes during their entity pass; GL attribute restoration alone
        // cannot undo that deferred state. Draw the hologram after the composite, with the other soft effects.
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public boolean writesDepth() {
        return true; // Real ingredient items still occlude other effects; the magical grid/result do not.
    }

    @Override
    public void renderDeferred(Entity entity, float partialTicks) {
        EntityPocketWorkbench workbench = (EntityPocketWorkbench) entity;
        float age = workbench.ticksExisted + partialTicks;
        float levitation = LEVITATION_BASE
            + LEVITATION_AMPLITUDE * (float) Math.sin(age * Math.PI * 2 / LEVITATION_PERIOD);
        float appearance = appearanceScale(age);

        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        // Keep alpha blending, current colour/normal, texture bindings and depth state local to this renderer.
        // In particular glBlendFunc(src, dst) alone cannot restore a shader pack's separate alpha factors.
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LIGHTING_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_POLYGON_BIT);
        GL11.glPushMatrix();
        try {
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glTranslated(
                entity.posX - RenderManager.renderPosX,
                entity.posY - RenderManager.renderPosY + levitation,
                entity.posZ - RenderManager.renderPosZ);
            GL11.glScalef(appearance, appearance, appearance);
            renderRing(age);
            GL11.glRotatef(workbench.getGridRotation() * 90, 0, 1, 0);
            renderTwistingGrid(age);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glDepthMask(true);
            renderIngredients(workbench, age);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            renderResult(workbench.getResult(), age);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private void renderRing(float age) {
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);
        int blendSourceAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int blendDestinationAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        int alphaFunction = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        float alphaReference = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        GL11.glPushMatrix();
        try {
            bindTexture(RING_TEXTURE);
            GL11.glRotatef(age * RING_ROTATION_PER_TICK, 0, 1, 0);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.01F);
            GL11.glDepthMask(false);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            // The ring borrows the frost sigil's cyan; tint against that cyan so it draws in the spell's colour
            float[] colour = SpellColours.colour(SpellIds.POCKET_WORKBENCH);
            float red = colour[0] / 0.43F, green = colour[1] / 0.98F, blue = colour[2];
            float brightest = Math.max(red, Math.max(green, blue));
            GL11.glColor4f(red / brightest, green / brightest, blue / brightest, 0.9F);

            renderRadiallyExpandedRing();
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glDepthMask(depthWrite);
            GL11.glAlphaFunc(alphaFunction, alphaReference);
            OpenGlHelper.glBlendFunc(blendSource, blendDestination, blendSourceAlpha, blendDestinationAlpha);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL11.GL_BLEND, blending);
            setEnabled(GL11.GL_CULL_FACE, culling);
            setEnabled(GL11.GL_ALPHA_TEST, alphaTest);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    private static void renderRadiallyExpandedRing() {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(FULL_BRIGHTNESS);
        tessellator.setNormal(0, 1, 0);
        for (int row = 0; row < RING_MESH_SEGMENTS; row++) {
            float firstV = (float) row / RING_MESH_SEGMENTS;
            float secondV = (float) (row + 1) / RING_MESH_SEGMENTS;
            for (int column = 0; column < RING_MESH_SEGMENTS; column++) {
                float firstU = (float) column / RING_MESH_SEGMENTS;
                float secondU = (float) (column + 1) / RING_MESH_SEGMENTS;
                addExpandedRingVertex(tessellator, firstU, secondV);
                addExpandedRingVertex(tessellator, secondU, secondV);
                addExpandedRingVertex(tessellator, secondU, firstV);
                addExpandedRingVertex(tessellator, firstU, firstV);
            }
        }
        tessellator.draw();
    }

    private static void addExpandedRingVertex(Tessellator tessellator, float u, float v) {
        float x = u * 2 - 1;
        float z = v * 2 - 1;
        float sourceRadius = (float) Math.sqrt(x * x + z * z);
        if (sourceRadius <= 1.0E-5F) {
            tessellator.addVertexWithUV(0, 0, 0, u, v);
            return;
        }
        float expansionProgress = clamp((sourceRadius - 0.2F) / 0.25F);
        expansionProgress = expansionProgress * expansionProgress * (3 - 2 * expansionProgress);
        float radialExpansion = RING_RADIUS - SOURCE_SIGIL_RADIUS * RING_STROKE_SCALE;
        float expandedRadius = sourceRadius * RING_STROKE_SCALE + radialExpansion * expansionProgress;
        float scale = expandedRadius / sourceRadius;
        tessellator.addVertexWithUV(x * scale, 0, z * scale, u, v);
    }

    private static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }

    private static void renderTwistingGrid(float age) {
        boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);
        int blendSourceAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int blendDestinationAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glDepthMask(false);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            float divider = (float) EntityPocketWorkbench.CELL_SIZE / 2;
            float edge = (float) EntityPocketWorkbench.GRID_SIZE / 2;
            renderRibbon(true, -edge, age, 0.8F);
            renderRibbon(true, edge, age, 2.5F);
            renderRibbon(false, -edge, age, 4.2F);
            renderRibbon(false, edge, age, 5.9F);
            renderRibbon(true, -divider, age, 0);
            renderRibbon(true, divider, age, 1.7F);
            renderRibbon(false, -divider, age, 3.4F);
            renderRibbon(false, divider, age, 5.1F);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glDepthMask(depthWrite);
            OpenGlHelper.glBlendFunc(blendSource, blendDestination, blendSourceAlpha, blendDestinationAlpha);
            setEnabled(GL11.GL_TEXTURE_2D, texture);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL11.GL_BLEND, blending);
            setEnabled(GL11.GL_CULL_FACE, culling);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static void renderRibbon(boolean alongZ, float fixed, float age, float phase) {
        // Wide ribbons in the spell's colour, thin ones in its glow
        float[] colour = SpellColours.colour(SpellIds.POCKET_WORKBENCH),
            glow = SpellColours.glow(SpellIds.POCKET_WORKBENCH);
        drawRibbon(alongZ, fixed, age, phase, 0.029F, colour[0], colour[1], colour[2], 0.34F);
        drawRibbon(alongZ, fixed, age, phase + 0.2F, 0.009F, glow[0], glow[1], glow[2], 0.92F);
        drawRibbon(alongZ, fixed, age, phase + (float) Math.PI, 0.02F, colour[0], colour[1], colour[2], 0.24F);
        drawRibbon(alongZ, fixed, age, phase + (float) Math.PI + 0.24F, 0.007F, glow[0], glow[1], glow[2], 0.74F);
    }

    private static void drawRibbon(boolean alongZ, float fixed, float age, float phase, float width, float red,
        float green, float blue, float alpha) {
        float half = (float) EntityPocketWorkbench.GRID_SIZE / 2;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(FULL_BRIGHTNESS);
        tessellator.setColorRGBA_F(red, green, blue, alpha);
        for (int segment = 0; segment < RIBBON_SEGMENTS; segment++) {
            float first = -half + 2 * half * segment / RIBBON_SEGMENTS;
            float second = -half + 2 * half * (segment + 1) / RIBBON_SEGMENTS;
            float firstOffset = flameOffset(first, age, phase);
            float secondOffset = flameOffset(second, age, phase);
            float firstWidth = width * flameWidth(first, age, phase);
            float secondWidth = width * flameWidth(second, age, phase);
            float firstY = flameHeight(first, age, phase);
            float secondY = flameHeight(second, age, phase);
            if (alongZ) {
                tessellator.addVertex(fixed + firstOffset - firstWidth, firstY, first);
                tessellator.addVertex(fixed + firstOffset + firstWidth, firstY, first);
                tessellator.addVertex(fixed + secondOffset + secondWidth, secondY, second);
                tessellator.addVertex(fixed + secondOffset - secondWidth, secondY, second);
            } else {
                tessellator.addVertex(first, firstY, fixed + firstOffset - firstWidth);
                tessellator.addVertex(first, firstY, fixed + firstOffset + firstWidth);
                tessellator.addVertex(second, secondY, fixed + secondOffset + secondWidth);
                tessellator.addVertex(second, secondY, fixed + secondOffset - secondWidth);
            }
        }
        tessellator.draw();
    }

    private static float flameOffset(float position, float age, float phase) {
        return 0.012F * (float) Math.sin(position * 14 + age * 0.19F + phase)
            + 0.006F * (float) Math.sin(position * 29 - age * 0.13F + phase * 1.7F)
            + 0.003F * (float) Math.sin(position * 47 + age * 0.08F - phase * 0.8F);
    }

    private static float flameWidth(float position, float age, float phase) {
        return 0.68F + 0.32F * (float) Math.sin(position * 25 - age * 0.22F + phase);
    }

    private static float flameHeight(float position, float age, float phase) {
        return 0.018F + 0.025F * (0.5F + 0.5F * (float) Math.sin(position * 16 - age * 0.17F + phase));
    }

    private void renderIngredients(EntityPocketWorkbench workbench, float age) {
        for (int slot = 0; slot < EntityPocketWorkbench.SLOT_COUNT; slot++) {
            ItemStack stack = workbench.getIngredient(slot);
            if (stack == null) {
                continue;
            }
            int row = slot / 3;
            int column = slot % 3;
            float x = (float) ((column - 1) * EntityPocketWorkbench.CELL_SIZE);
            float z = (float) ((row - 1) * EntityPocketWorkbench.CELL_SIZE);
            boolean threeDimensional = rendersAsThreeDimensionalBlock(stack);
            float bob = (threeDimensional ? 0.16F : 0.055F) + 0.012F * (float) Math.sin(age * 0.16F + slot * 1.7F);
            GL11.glPushMatrix();
            try {
                GL11.glTranslatef(x, bob, z);
                if (threeDimensional) {
                    GL11.glRotatef(age * 0.7F + slot * 19, 0, 1, 0);
                } else {
                    GL11.glRotatef(90, 1, 0, 0);
                    GL11.glRotatef(180, 0, 0, 1);
                }
                GL11.glScalef(0.27F, 0.27F, 0.27F);
                renderStack(stack, 1, 1, 1, 1);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    private void renderResult(ItemStack result, float age) {
        if (result == null) {
            return;
        }
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(0, 0.92F + 0.06F * (float) Math.sin(age * 0.1F), 0);
            GL11.glRotatef(age * 2.8F, 0, 1, 0);
            GL11.glScalef(0.52F, 0.52F, 0.52F);
            float[] glow = SpellColours.glow(SpellIds.POCKET_WORKBENCH);
            renderStack(result, glow[0], glow[1], glow[2], RESULT_ALPHA);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void renderStack(ItemStack stack, float red, float green, float blue, float alpha) {
        if (rendersAsThreeDimensionalBlock(stack)) {
            renderBlockItem(stack, red, green, blue, alpha);
        } else {
            renderItemIcon(stack, red, green, blue, alpha);
        }
    }

    private static boolean rendersAsThreeDimensionalBlock(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBlock)) {
            return false;
        }
        Block block = Block.getBlockFromItem(stack.getItem());
        return block != null && RenderBlocks.renderItemIn3d(block.getRenderType());
    }

    private void renderBlockItem(ItemStack stack, float red, float green, float blue, float alpha) {
        Block block = Block.getBlockFromItem(stack.getItem());
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean rescaleNormal = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);
        int blendSourceAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int blendDestinationAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        boolean inventoryTint = blockRenderer.useInventoryTint;

        try {
            bindTexture(TextureMap.locationBlocksTexture);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            if (block.getRenderBlockPass() > 0 || alpha < 1) {
                GL11.glEnable(GL11.GL_BLEND);
                OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            }
            blockRenderer.useInventoryTint = alpha >= 1;
            GL11.glColor4f(red, green, blue, alpha);
            blockRenderer.renderBlockAsItem(block, stack.getItemDamage(), 1);
        } finally {
            blockRenderer.useInventoryTint = inventoryTint;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glDepthMask(depthWrite);
            OpenGlHelper.glBlendFunc(blendSource, blendDestination, blendSourceAlpha, blendDestinationAlpha);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL11.GL_BLEND, blending);
            setEnabled(GL11.GL_CULL_FACE, culling);
            setEnabled(GL11.GL_ALPHA_TEST, alphaTest);
            setEnabled(GL12.GL_RESCALE_NORMAL, rescaleNormal);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private void renderItemIcon(ItemStack stack, float red, float green, float blue, float alpha) {
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean rescaleNormal = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);
        int blendSourceAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int blendDestinationAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(-0.5F, -0.5F, 0);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            bindTexture(
                stack.getItemSpriteNumber() == 0 ? TextureMap.locationBlocksTexture : TextureMap.locationItemsTexture);
            int passes = stack.getItem()
                .getRenderPasses(stack.getItemDamage());
            for (int pass = 0; pass < passes; pass++) {
                IIcon icon = stack.getItem()
                    .getIcon(stack, pass);
                if (icon == null) {
                    continue;
                }
                int color = stack.getItem()
                    .getColorFromItemStack(stack, pass);
                GL11.glColor4f(
                    (color >> 16 & 255) / 255F * red,
                    (color >> 8 & 255) / 255F * green,
                    (color & 255) / 255F * blue,
                    alpha);
                ItemRenderer.renderItemIn2D(
                    Tessellator.instance,
                    icon.getMaxU(),
                    icon.getMinV(),
                    icon.getMinU(),
                    icon.getMaxV(),
                    icon.getIconWidth(),
                    icon.getIconHeight(),
                    0.0625F);
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            OpenGlHelper.glBlendFunc(blendSource, blendDestination, blendSourceAlpha, blendDestinationAlpha);
            setEnabled(GL11.GL_BLEND, blending);
            setEnabled(GL11.GL_CULL_FACE, culling);
            setEnabled(GL12.GL_RESCALE_NORMAL, rescaleNormal);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    private static float appearanceScale(float age) {
        float progress = Math.max(0, Math.min(1, age / 10));
        return (float) Math.pow(progress, 0.4);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return RING_TEXTURE;
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }
}
