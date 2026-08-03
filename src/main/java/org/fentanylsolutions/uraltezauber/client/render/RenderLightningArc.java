package org.fentanylsolutions.uraltezauber.client.render;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.client.entity.EntityLightningArcFX;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderLightningArc extends Render {

    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final double MAX_SEGMENT_LENGTH = 0.6;
    private static final double VERTEX_JITTER = 0.18;
    private static final float FORK_CHANCE = 0.3F;
    private static final double BASE_HALF_WIDTH = 0.04 * 2.4;
    private static final float COMPLEMENTARY_BRIGHTNESS_BOOST = 1;

    private static ResourceLocation neutralTexture;
    private static boolean shaderPackLookupComplete;
    private static Method currentShaderPackNameMethod;

    public RenderLightningArc() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityLightningArcFX arc = (EntityLightningArcFX) entity;
        Vec3 start = arc.getRenderStart();
        Vec3 end = arc.getRenderEnd(partialTicks);
        double endX = end.xCoord - start.xCoord;
        double endY = end.yCoord - start.yCoord;
        double endZ = end.zCoord - start.zCoord;
        double length = Math.sqrt(endX * endX + endY * endY + endZ * endZ);
        if (length < 0.001) {
            return;
        }

        Random random = new Random(arc.getVisualSeed() + arc.ticksExisted);
        int segmentCount = Math.max(1, (int) Math.round(length / MAX_SEGMENT_LENGTH));
        List<Vec3> points = createMainPath(random, endX, endY, endZ, segmentCount);
        List<Vec3[]> forks = createForks(random, points, endX / length, endY / length, endZ / length);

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
            GL11.glTranslated(
                start.xCoord - RenderManager.renderPosX,
                start.yCoord - RenderManager.renderPosY,
                start.zCoord - RenderManager.renderPosZ);
            bindNeutralTexture();
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDepthMask(false);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);

            drawLayer(points, forks, BASE_HALF_WIDTH, 0.2F, 0.6F, 1, 0.3F);
            drawLayer(points, forks, BASE_HALF_WIDTH * 0.6, 0.6F, 0.8F, 1, 0.65F);
            drawLayer(points, forks, BASE_HALF_WIDTH * 0.25, 1, 1, 1, 1);
            if (isComplementaryShaderPackActive()) {
                drawLayer(points, forks, BASE_HALF_WIDTH, 0.2F, 0.6F, 1, 0.3F * COMPLEMENTARY_BRIGHTNESS_BOOST);
                drawLayer(points, forks, BASE_HALF_WIDTH * 0.6, 0.6F, 0.8F, 1, 0.65F * COMPLEMENTARY_BRIGHTNESS_BOOST);
                drawLayer(points, forks, BASE_HALF_WIDTH * 0.25, 1, 1, 1, COMPLEMENTARY_BRIGHTNESS_BOOST);
            }
            writeCoreDepth(points, forks);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static void writeCoreDepth(List<Vec3> points, List<Vec3[]> forks) {
        // The translucent shells must all be drawn before anything writes depth, otherwise each shell hides the
        // brighter layers inside it. The white core is opaque, though, so recording only its finished silhouette
        // lets clouds rendered later respect the ray without changing the ray's appearance.
        GL11.glColorMask(false, false, false, false);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        drawLayer(points, forks, BASE_HALF_WIDTH * 0.25, 1, 1, 1, 1);
    }

    private static List<Vec3> createMainPath(Random random, double endX, double endY, double endZ, int segmentCount) {
        List<Vec3> points = new ArrayList<>(segmentCount + 1);
        points.add(Vec3.createVectorHelper(0, 0, 0));
        for (int segment = 1; segment < segmentCount; segment++) {
            double progress = (double) segment / segmentCount;
            points.add(
                Vec3.createVectorHelper(
                    endX * progress + jitter(random),
                    endY * progress + jitter(random),
                    endZ * progress + jitter(random)));
        }
        points.add(Vec3.createVectorHelper(endX, endY, endZ));
        return points;
    }

    private static List<Vec3[]> createForks(Random random, List<Vec3> points, double directionX, double directionY,
        double directionZ) {
        List<Vec3[]> forks = new ArrayList<>();
        for (int index = 1; index < points.size() - 1; index++) {
            if (random.nextFloat() >= FORK_CHANCE) {
                continue;
            }
            Vec3 start = points.get(index);
            double length = 0.2 + random.nextDouble() * 0.4;
            Vec3 end = Vec3.createVectorHelper(
                start.xCoord + directionX * length + jitter(random) * 2,
                start.yCoord + directionY * length + jitter(random) * 2,
                start.zCoord + directionZ * length + jitter(random) * 2);
            forks.add(new Vec3[] { start, end });
        }
        return forks;
    }

    static void drawLayer(List<Vec3> points, List<Vec3[]> forks, double halfWidth, float red, float green, float blue,
        float alpha) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(FULL_BRIGHTNESS);
        tessellator.setColorRGBA_F(red, green, blue, alpha);
        for (int index = 0; index < points.size() - 1; index++) {
            drawSegment(tessellator, points.get(index), points.get(index + 1), halfWidth);
        }

        for (Vec3[] fork : forks) {
            drawSegment(tessellator, fork[0], fork[1], halfWidth * 0.75);
        }
        tessellator.draw();
    }

    static void drawForkLayer(List<Vec3[]> forks, double halfWidth, float red, float green, float blue, float alpha) {
        if (forks.isEmpty()) {
            return;
        }
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(FULL_BRIGHTNESS);
        tessellator.setColorRGBA_F(red, green, blue, alpha);
        for (Vec3[] fork : forks) {
            drawSegment(tessellator, fork[0], fork[1], halfWidth);
        }
        tessellator.draw();
    }

    private static void drawSegment(Tessellator tessellator, Vec3 start, Vec3 end, double halfWidth) {
        double segmentX = end.xCoord - start.xCoord;
        double segmentY = end.yCoord - start.yCoord;
        double segmentZ = end.zCoord - start.zCoord;
        double segmentLength = Math.sqrt(segmentX * segmentX + segmentY * segmentY + segmentZ * segmentZ);
        if (segmentLength < 0.0001) {
            return;
        }

        double directionX = segmentX / segmentLength;
        double directionY = segmentY / segmentLength;
        double directionZ = segmentZ / segmentLength;
        double referenceX = Math.abs(directionY) > 0.9 ? 1 : 0;
        double referenceY = Math.abs(directionY) > 0.9 ? 0 : 1;

        double sideX = -directionZ * referenceY;
        double sideY = directionZ * referenceX;
        double sideZ = directionX * referenceY - directionY * referenceX;
        double sideLength = Math.sqrt(sideX * sideX + sideY * sideY + sideZ * sideZ);
        sideX = sideX / sideLength * halfWidth;
        sideY = sideY / sideLength * halfWidth;
        sideZ = sideZ / sideLength * halfWidth;

        double upX = sideY * directionZ - sideZ * directionY;
        double upY = sideZ * directionX - sideX * directionZ;
        double upZ = sideX * directionY - sideY * directionX;

        addSide(
            tessellator,
            start,
            end,
            -sideX - upX,
            -sideY - upY,
            -sideZ - upZ,
            sideX - upX,
            sideY - upY,
            sideZ - upZ);
        addSide(tessellator, start, end, sideX - upX, sideY - upY, sideZ - upZ, sideX + upX, sideY + upY, sideZ + upZ);
        addSide(
            tessellator,
            start,
            end,
            sideX + upX,
            sideY + upY,
            sideZ + upZ,
            -sideX + upX,
            -sideY + upY,
            -sideZ + upZ);
        addSide(
            tessellator,
            start,
            end,
            -sideX + upX,
            -sideY + upY,
            -sideZ + upZ,
            -sideX - upX,
            -sideY - upY,
            -sideZ - upZ);
    }

    private static void addSide(Tessellator tessellator, Vec3 start, Vec3 end, double firstX, double firstY,
        double firstZ, double secondX, double secondY, double secondZ) {
        tessellator.addVertexWithUV(start.xCoord + firstX, start.yCoord + firstY, start.zCoord + firstZ, 0, 0);
        tessellator.addVertexWithUV(end.xCoord + firstX, end.yCoord + firstY, end.zCoord + firstZ, 1, 0);
        tessellator.addVertexWithUV(end.xCoord + secondX, end.yCoord + secondY, end.zCoord + secondZ, 1, 1);
        tessellator.addVertexWithUV(start.xCoord + secondX, start.yCoord + secondY, start.zCoord + secondZ, 0, 1);
    }

    static void bindNeutralTexture() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (neutralTexture == null) {
            DynamicTexture texture = new DynamicTexture(2, 2);
            int[] pixels = texture.getTextureData();
            for (int index = 0; index < pixels.length; index++) {
                pixels[index] = 0xFFFFFFFF;
            }
            texture.updateDynamicTexture();
            neutralTexture = minecraft.getTextureManager()
                .getDynamicTextureLocation("uraltezauber_lightning_arc", texture);
        }
        minecraft.getTextureManager()
            .bindTexture(neutralTexture);
    }

    private static boolean isComplementaryShaderPackActive() {
        if (!shaderPackLookupComplete) {
            shaderPackLookupComplete = true;
            if (Loader.isModLoaded("angelica")) {
                try {
                    currentShaderPackNameMethod = Class.forName("net.coderbot.iris.Iris")
                        .getMethod("getCurrentPackName");
                } catch (ReflectiveOperationException ignored) {
                    currentShaderPackNameMethod = null;
                }
            }
        }
        if (currentShaderPackNameMethod == null) {
            return false;
        }
        try {
            Object packName = currentShaderPackNameMethod.invoke(null);
            return packName instanceof String && ((String) packName).toLowerCase(Locale.ROOT)
                .contains("complementary");
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private static double jitter(Random random) {
        return (random.nextDouble() * 2 - 1) * VERTEX_JITTER;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
