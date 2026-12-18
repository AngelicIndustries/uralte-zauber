package industries.angelic.uraltezauber.client.render;

import java.nio.FloatBuffer;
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

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector4f;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.client.entity.EntityLightningArcFX;
import industries.angelic.uraltezauber.common.casting.RayCasting;

@SideOnly(Side.CLIENT)
public final class RenderLightningArc extends Render {

    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final double MAX_SEGMENT_LENGTH = 0.6;
    private static final double MIN_SEGMENT_LENGTH = 0.2;
    private static final double VERTEX_JITTER = 0.15;
    private static final int MAX_FORK_SEGMENTS = 3;
    private static final float FORK_CHANCE = 0.3F;
    private static final double ORIGINAL_FIRST_PERSON_FORWARD_OFFSET = 1.2;
    static final double BASE_HALF_WIDTH = 0.04;
    private static final double READY_CORONA_MIDDLE_WIDTH_SCALE = 0.052 / 0.09;
    private static final double READY_CORONA_CORE_WIDTH_SCALE = 0.021 / 0.09;

    private static ResourceLocation neutralTexture;
    private static int lastDiagnosticTick = Integer.MIN_VALUE;
    private static String diagnosticSummary = "Lightning render: waiting for an arc";

    public RenderLightningArc() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (ShaderPackCompatibility.isShadowPass()) {
            return;
        }
        EntityLightningArcFX arc = (EntityLightningArcFX) entity;
        Vec3 start = arc.getRenderStart(partialTicks);
        Vec3 end = arc.getRenderEnd(partialTicks, start);
        double endX = end.xCoord - start.xCoord;
        double endY = end.yCoord - start.yCoord;
        double endZ = end.zCoord - start.zCoord;
        double length = Math.sqrt(endX * endX + endY * endY + endZ * endZ);
        if (length < 0.001) {
            return;
        }

        ArcGeometry geometry = createGeometry(
            new Random(arc.getVisualSeed() + arc.ticksExisted),
            length,
            !arc.hasTarget(),
            arc.usesFirstPersonWandTip());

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
            float arcYaw = (float) Math.toDegrees(Math.atan2(endX, endZ));
            float arcPitch = (float) Math.toDegrees(-Math.atan2(endY, Math.sqrt(endX * endX + endZ * endZ)));
            GL11.glRotatef(arcYaw, 0, 1, 0);
            GL11.glRotatef(arcPitch, 1, 0, 0);
            bindNeutralTexture();
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);

            boolean shaders = ShaderPackCompatibility.isShaderPackActive();
            String packName = shaders ? ShaderPackCompatibility.currentShaderPackName() : null;
            boolean readyEffectStyle = usesReadyEffectStyle(packName);
            String mode;
            if (readyEffectStyle) {
                // This is the exact color, blend and tube recipe used by the ready lightning corona, scaled up so
                // its outer layer reaches the ray's established width.
                GL11.glDisable(GL11.GL_CULL_FACE);
                GL11.glDisable(GL11.GL_ALPHA_TEST);
                GL11.glDepthFunc(GL11.GL_LEQUAL);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                mode = "shader ready-effect tube";
            } else {
                OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
                mode = shaders ? "shader additive tube" : "vanilla additive tube";
            }
            recordDiagnostics(arc, geometry, length, mode, packName);
            double width = BASE_HALF_WIDTH * arc.widthScale;
            // The outer shell in the spell's colour, the middle one in its glow, the core white
            float[] colour = SpellColours.colour(arc.getSpellId()), glow = SpellColours.glow(arc.getSpellId());
            if (readyEffectStyle) {
                drawLightningLayer(geometry, width, colour[0], colour[1], colour[2], 0.28F, true);
                drawLightningLayer(
                    geometry,
                    width * READY_CORONA_MIDDLE_WIDTH_SCALE,
                    glow[0],
                    glow[1],
                    glow[2],
                    0.68F,
                    true);
                drawLightningLayer(geometry, width * READY_CORONA_CORE_WIDTH_SCALE, 0.92F, 1, 1, 1, true);
                writeCoreDepth(geometry, width * READY_CORONA_CORE_WIDTH_SCALE, 0.92F, 1, 1, true);
            } else {
                drawLightningLayer(geometry, width * 0.25, 1, 1, 1, 1, false);
                drawLightningLayer(geometry, width * 0.6, glow[0], glow[1], glow[2], 0.65F, false);
                drawLightningLayer(geometry, width, colour[0], colour[1], colour[2], 0.3F, false);
                writeCoreDepth(geometry, width * 0.25, 1, 1, 1, false);
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static void writeCoreDepth(ArcGeometry geometry, double halfWidth, float red, float green, float blue,
        boolean readyEffectStyle) {
        // The translucent shells must all be drawn before anything writes depth, otherwise each shell hides the
        // brighter layers inside it. The white core is opaque, though, so recording only its finished silhouette
        // lets clouds rendered later respect the ray without changing the ray's appearance.
        GL11.glColorMask(false, false, false, false);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        drawLightningLayer(geometry, halfWidth, red, green, blue, 1, readyEffectStyle);
    }

    static ArcGeometry createGeometry(Random random, double length, boolean freeEnd) {
        return createGeometry(random, length, freeEnd, false);
    }

    static ArcGeometry createGeometry(Random random, double length, boolean freeEnd, boolean stabilizeWandTip) {
        int segmentCount = Math.max(1, (int) Math.round(length / MAX_SEGMENT_LENGTH));
        List<Vec3> points = new ArrayList<>(segmentCount + 1);
        List<Branch> branches = new ArrayList<>();
        double x = 0;
        double y = 0;
        double z = 0;
        points.add(point(x, y, z));

        for (int segment = 0; segment < segmentCount - 1; segment++) {
            double nextZ = z + length / segmentCount;
            double nextScale = jitterScale(nextZ, stabilizeWandTip);
            double nextX = jitter(random) * nextScale;
            double nextY = jitter(random) * nextScale;
            points.add(point(nextX, nextY, nextZ));

            if (random.nextFloat() < FORK_CHANCE) {
                List<Vec3> forkPoints = new ArrayList<>();
                double forkX = x;
                double forkY = y;
                double forkZ = z;
                forkPoints.add(point(forkX, forkY, forkZ));

                // The condition deliberately samples again on every pass, matching Wizardry 1.12.2 exactly.
                for (int forkSegment = 0; forkSegment < random.nextInt(MAX_FORK_SEGMENTS - 1) + 1; forkSegment++) {
                    double forkJitterX = jitter(random);
                    double forkJitterY = jitter(random);
                    double nextForkZ = forkZ + MIN_SEGMENT_LENGTH
                        + random.nextDouble() * (MAX_SEGMENT_LENGTH - MIN_SEGMENT_LENGTH);
                    double forkScale = jitterScale(nextForkZ, stabilizeWandTip);
                    double nextForkX = forkX + forkJitterX * forkScale;
                    double nextForkY = forkY + forkJitterY * forkScale;
                    forkPoints.add(point(nextForkX, nextForkY, nextForkZ));

                    if (random.nextFloat() < FORK_CHANCE) {
                        double nestedJitterX = jitter(random);
                        double nestedJitterY = jitter(random);
                        double nestedZ = forkZ + MIN_SEGMENT_LENGTH
                            + random.nextDouble() * (MAX_SEGMENT_LENGTH - MIN_SEGMENT_LENGTH);
                        double nestedScale = jitterScale(nestedZ, stabilizeWandTip);
                        branches.add(
                            new Branch(
                                new Vec3[] { point(forkX, forkY, forkZ),
                                    point(
                                        forkX + nestedJitterX * nestedScale,
                                        forkY + nestedJitterY * nestedScale,
                                        nestedZ) },
                                0.6));
                    }
                    forkX = nextForkX;
                    forkY = nextForkY;
                    forkZ = nextForkZ;
                }
                branches.add(new Branch(forkPoints.toArray(new Vec3[forkPoints.size()]), 0.8));
            }
            x = nextX;
            y = nextY;
            z = nextZ;
        }

        double endpointScale = jitterScale(length, stabilizeWandTip);
        points.add(
            point(freeEnd ? jitter(random) * endpointScale : 0, freeEnd ? jitter(random) * endpointScale : 0, length));
        return new ArcGeometry(points, branches);
    }

    private static void drawLightningLayer(ArcGeometry geometry, double halfWidth, float red, float green, float blue,
        float alpha, boolean readyEffectStyle) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(FULL_BRIGHTNESS);
        tessellator.setColorRGBA_F(red, green, blue, alpha);
        drawArcPath(tessellator, geometry.points, halfWidth, readyEffectStyle);
        for (Branch branch : geometry.branches) {
            drawArcPath(tessellator, branch.points, halfWidth * branch.widthScale, readyEffectStyle);
        }
        tessellator.draw();
    }

    static String diagnosticSummary() {
        return diagnosticSummary;
    }

    static boolean usesReadyEffectStyle(String packName) {
        return packName != null && packName.toLowerCase(Locale.ROOT)
            .contains("complementary");
    }

    private static void recordDiagnostics(EntityLightningArcFX arc, ArcGeometry geometry, double length, String mode,
        String packName) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null || !UralteZauber.isDebugMode() && !LightningWandTipCad.isEnabled()) {
            return;
        }
        Matrix4f modelView = currentModelView();
        Matrix4f projection = currentProjection();
        Vec3 startPoint = geometry.points.get(0);
        Vec3 nearPoint = geometry.points.size() > 1 ? geometry.points.get(1) : geometry.points.get(0);
        Vec3 endPoint = geometry.points.get(geometry.points.size() - 1);
        double startHalfPixels = projectedHalfWidth(startPoint, BASE_HALF_WIDTH, modelView, projection, minecraft);
        double nearHalfPixels = projectedHalfWidth(nearPoint, BASE_HALF_WIDTH, modelView, projection, minecraft);
        double endHalfPixels = projectedHalfWidth(endPoint, BASE_HALF_WIDTH, modelView, projection, minecraft);
        Vec3 startEye = toEye(point(0, 0, 0), modelView);
        Vec3 endEye = toEye(point(0, 0, length), modelView);
        if (packName == null) {
            packName = ShaderPackCompatibility.isShaderPackActive() ? "unknown shader" : "shaders off";
        }
        int activeTipArcs = countActiveTipArcs(minecraft);
        diagnosticSummary = String.format(
            Locale.ROOT,
            "Lightning render: %s | %s | outer half-width %.1f / %.1f / %.1f px | %d live arcs",
            packName,
            mode,
            startHalfPixels,
            nearHalfPixels,
            endHalfPixels,
            activeTipArcs);

        int tick = minecraft.thePlayer.ticksExisted;
        if (lastDiagnosticTick != Integer.MIN_VALUE && tick - lastDiagnosticTick < 20) {
            return;
        }
        lastDiagnosticTick = tick;
        UralteZauber.debug(
            "[LIGHTNING_RENDER] pack={} mode={} firstPersonTip={} display={}x{} length={} eyeDepth={}..{} "
                + "outerHalfPixels=start:{}/near:{}/end:{} nearDistance={} activeTipArcs={} "
                + "blend={}/{} cull={} depthTest={}",
            packName,
            mode,
            arc.usesFirstPersonWandTip(),
            minecraft.displayWidth,
            minecraft.displayHeight,
            decimal(length),
            decimal(-startEye.zCoord),
            decimal(-endEye.zCoord),
            decimal(startHalfPixels),
            decimal(nearHalfPixels),
            decimal(endHalfPixels),
            decimal(nearPoint.zCoord),
            activeTipArcs,
            GL11.glGetInteger(GL11.GL_BLEND_SRC),
            GL11.glGetInteger(GL11.GL_BLEND_DST),
            GL11.glIsEnabled(GL11.GL_CULL_FACE),
            GL11.glIsEnabled(GL11.GL_DEPTH_TEST));
    }

    private static int countActiveTipArcs(Minecraft minecraft) {
        if (minecraft.theWorld == null) {
            return 0;
        }
        int count = 0;
        for (Object loadedEntity : minecraft.theWorld.loadedEntityList) {
            if (loadedEntity instanceof EntityLightningArcFX) {
                EntityLightningArcFX loadedArc = (EntityLightningArcFX) loadedEntity;
                if (!loadedArc.isDead && loadedArc.usesFirstPersonWandTip()) {
                    count++;
                }
            }
        }
        return count;
    }

    private static double projectedHalfWidth(Vec3 centerPoint, double halfWidth, Matrix4f modelView,
        Matrix4f projection, Minecraft minecraft) {
        Vec3 center = projectToScreen(centerPoint, modelView, projection, minecraft);
        Vec3 xEdge = projectToScreen(centerPoint.addVector(halfWidth, 0, 0), modelView, projection, minecraft);
        Vec3 yEdge = projectToScreen(centerPoint.addVector(0, halfWidth, 0), modelView, projection, minecraft);
        if (center == null || xEdge == null || yEdge == null) {
            return Double.NaN;
        }
        return Math.max(screenDistance(center, xEdge), screenDistance(center, yEdge));
    }

    private static Vec3 projectToScreen(Vec3 local, Matrix4f modelView, Matrix4f projection, Minecraft minecraft) {
        Vector4f eye = Matrix4f.transform(
            modelView,
            new Vector4f((float) local.xCoord, (float) local.yCoord, (float) local.zCoord, 1),
            null);
        Vector4f clip = Matrix4f.transform(projection, eye, null);
        if (Math.abs(clip.w) < 1.0E-6F) {
            return null;
        }
        double inverseW = 1 / clip.w;
        return Vec3.createVectorHelper(
            (clip.x * inverseW * 0.5 + 0.5) * minecraft.displayWidth,
            (0.5 - clip.y * inverseW * 0.5) * minecraft.displayHeight,
            clip.z * inverseW);
    }

    private static double screenDistance(Vec3 first, Vec3 second) {
        double x = second.xCoord - first.xCoord;
        double y = second.yCoord - first.yCoord;
        return Math.sqrt(x * x + y * y);
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }

    private static void drawArcPath(Tessellator tessellator, List<Vec3> points, double halfWidth,
        boolean readyEffectStyle) {
        if (!readyEffectStyle) {
            drawShearedPath(tessellator, points, halfWidth);
            return;
        }
        for (int index = 0; index < points.size() - 1; index++) {
            drawSegment(tessellator, points.get(index), points.get(index + 1), halfWidth);
        }
    }

    private static void drawArcPath(Tessellator tessellator, Vec3[] points, double halfWidth,
        boolean readyEffectStyle) {
        if (!readyEffectStyle) {
            drawShearedPath(tessellator, points, halfWidth);
            return;
        }
        for (int index = 0; index < points.length - 1; index++) {
            drawSegment(tessellator, points[index], points[index + 1], halfWidth);
        }
    }

    private static void drawShearedPath(Tessellator tessellator, List<Vec3> points, double halfWidth) {
        for (int index = 0; index < points.size() - 1; index++) {
            drawShearedSegment(tessellator, points.get(index), points.get(index + 1), halfWidth);
        }
    }

    private static void drawShearedPath(Tessellator tessellator, Vec3[] points, double halfWidth) {
        for (int index = 0; index < points.length - 1; index++) {
            drawShearedSegment(tessellator, points[index], points[index + 1], halfWidth);
        }
    }

    private static void drawShearedSegment(Tessellator tessellator, Vec3 start, Vec3 end, double halfWidth) {
        addShearedSide(tessellator, start, end, -halfWidth, -halfWidth, -halfWidth, halfWidth);
        addShearedSide(tessellator, start, end, -halfWidth, halfWidth, halfWidth, halfWidth);
        addShearedSide(tessellator, start, end, halfWidth, halfWidth, halfWidth, -halfWidth);
        addShearedSide(tessellator, start, end, halfWidth, -halfWidth, -halfWidth, -halfWidth);
    }

    private static void addShearedSide(Tessellator tessellator, Vec3 start, Vec3 end, double firstX, double firstY,
        double secondX, double secondY) {
        tessellator.addVertexWithUV(start.xCoord + firstX, start.yCoord + firstY, start.zCoord, 0, 0);
        tessellator.addVertexWithUV(end.xCoord + firstX, end.yCoord + firstY, end.zCoord, 1, 0);
        tessellator.addVertexWithUV(end.xCoord + secondX, end.yCoord + secondY, end.zCoord, 1, 1);
        tessellator.addVertexWithUV(start.xCoord + secondX, start.yCoord + secondY, start.zCoord, 0, 1);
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
            for (int index = 0; index < fork.length - 1; index++) {
                drawSegment(tessellator, fork[index], fork[index + 1], halfWidth * 0.75);
            }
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
            for (int index = 0; index < fork.length - 1; index++) {
                drawSegment(tessellator, fork[index], fork[index + 1], halfWidth);
            }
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

    private static double jitter(Random random) {
        return (random.nextDouble() * 2 - 1) * VERTEX_JITTER;
    }

    private static double jitterScale(double axialDistance, boolean stabilizeWandTip) {
        if (!stabilizeWandTip) {
            return 1;
        }
        // Our ray begins at the visible wand tip, 0.6 blocks in front of the camera, while the original particle
        // began 1.2 blocks forward. Compensating for that projection distance preserves the intentional tip origin
        // without magnifying near-camera kinks and forks into violent screen-space jumps.
        double distance = Math.max(0, axialDistance);
        return (RayCasting.VISUAL_FORWARD_OFFSET + distance) / (ORIGINAL_FIRST_PERSON_FORWARD_OFFSET + distance);
    }

    private static Vec3 point(double x, double y, double z) {
        return Vec3.createVectorHelper(x, y, z);
    }

    private static Vec3 toEye(Vec3 point, Matrix4f matrix) {
        Vector4f eye = Matrix4f
            .transform(matrix, new Vector4f((float) point.xCoord, (float) point.yCoord, (float) point.zCoord, 1), null);
        double inverseW = Math.abs(eye.w) < 1.0E-6F ? 1 : 1 / eye.w;
        return Vec3.createVectorHelper(eye.x * inverseW, eye.y * inverseW, eye.z * inverseW);
    }

    private static Matrix4f currentModelView() {
        return currentMatrix(GL11.GL_MODELVIEW_MATRIX);
    }

    static Matrix4f currentProjection() {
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

    static final class ArcGeometry {

        final List<Vec3> points;
        final List<Branch> branches;

        ArcGeometry(List<Vec3> points, List<Branch> branches) {
            this.points = points;
            this.branches = branches;
        }
    }

    static final class Branch {

        final Vec3[] points;
        final double widthScale;

        Branch(Vec3[] points, double widthScale) {
            this.points = points;
            this.widthScale = widthScale;
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
