package org.fentanylsolutions.uraltezauber.client.render;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Late-rendered magical impact refraction and shader-safe flashes. */
@SideOnly(Side.CLIENT)
public final class FirebombShockwaves {

    public static final FirebombShockwaves INSTANCE = new FirebombShockwaves();

    private static final int LONGITUDE_SEGMENTS = 48;
    private static final int LATITUDE_SEGMENTS = 12;
    private static final double DURATION_TICKS = 12;
    private static final double INITIAL_RADIUS = 0.12;
    private static final double MAXIMUM_RADIUS = 2.15;
    private static final double FLASH_DURATION_TICKS = 6;
    private static final ResourceLocation PARTICLE_TEXTURE = new ResourceLocation("textures/particle/particles.png");

    private final List<Shockwave> shockwaves = new ArrayList<>();
    private final List<Flash> flashes = new ArrayList<>();
    private int capturedTexture = -1;
    private int capturedWidth;
    private int capturedHeight;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    public static void spawn(World world, double x, double y, double z, float blastMultiplier) {
        if (world != null) {
            INSTANCE.shockwaves
                .add(new Shockwave(world, x, y, z, Math.max(0.1F, blastMultiplier), world.getTotalWorldTime()));
        }
    }

    public static void spawnFlash(World world, double x, double y, double z, float red, float green, float blue,
        float scale) {
        if (world != null) {
            INSTANCE.flashes.add(new Flash(world, x, y, z, red, green, blue, scale, world.getTotalWorldTime()));
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            shockwaves.clear();
            flashes.clear();
            return;
        }

        double now = world.getTotalWorldTime() + event.partialTicks;
        Iterator<Shockwave> iterator = shockwaves.iterator();
        while (iterator.hasNext()) {
            Shockwave shockwave = iterator.next();
            if (shockwave.world != world || now - shockwave.startTick >= DURATION_TICKS) {
                iterator.remove();
            }
        }
        Iterator<Flash> flashIterator = flashes.iterator();
        while (flashIterator.hasNext()) {
            Flash flash = flashIterator.next();
            if (flash.world != world || now - flash.startTick >= FLASH_DURATION_TICKS) {
                flashIterator.remove();
            }
        }
        if (shockwaves.isEmpty() && flashes.isEmpty()) {
            return;
        }

        FloatBuffer modelView = BufferUtils.createFloatBuffer(16);
        FloatBuffer projection = BufferUtils.createFloatBuffer(16);
        IntBuffer viewport = BufferUtils.createIntBuffer(16);
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, modelView);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
        int width = viewport.get(2);
        int height = viewport.get(3);
        if (width <= 0 || height <= 0) {
            return;
        }

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            if (!shockwaves.isEmpty()) {
                captureFramebuffer(viewport.get(0), viewport.get(1), width, height);
                configureRefractionState();
                for (Shockwave shockwave : shockwaves) {
                    double progress = clamp((now - shockwave.startTick) / DURATION_TICKS, 0, 1);
                    renderShockwave(shockwave, progress, modelView, projection, viewport);
                }
            }
            if (!flashes.isEmpty()) {
                renderFlashes(minecraft, now);
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static void renderFlashes(Minecraft minecraft, double now) {
        configureFlashState();
        minecraft.getTextureManager()
            .bindTexture(PARTICLE_TEXTURE);
        int minimumFilter = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER);
        int magnificationFilter = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        for (Flash flash : INSTANCE.flashes) {
            renderFlash(flash, now);
        }
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, minimumFilter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, magnificationFilter);
    }

    private static void configureFlashState() {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void renderFlash(Flash flash, double now) {
        double age = now - flash.startTick;
        float scale = flash.scale * MathHelper.sin((float) ((age - 1) / FLASH_DURATION_TICKS * Math.PI));
        float alpha = (float) (0.6 - (age - 1) / FLASH_DURATION_TICKS * 0.5);
        double centerX = flash.x - RenderManager.renderPosX;
        double centerY = flash.y - RenderManager.renderPosY;
        double centerZ = flash.z - RenderManager.renderPosZ;
        Basis basis = Basis.facingViewer(centerX, centerY, centerZ);
        if (basis == null) {
            return;
        }

        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(15728880);
        tessellator.setColorRGBA_F(flash.red, flash.green, flash.blue, alpha);
        addFlashVertex(tessellator, centerX, centerY, centerZ, basis, -scale, -scale, 0.5, 0.375);
        addFlashVertex(tessellator, centerX, centerY, centerZ, basis, -scale, scale, 0.5, 0.125);
        addFlashVertex(tessellator, centerX, centerY, centerZ, basis, scale, scale, 0.25, 0.125);
        addFlashVertex(tessellator, centerX, centerY, centerZ, basis, scale, -scale, 0.25, 0.375);
        tessellator.draw();
    }

    private static void addFlashVertex(Tessellator tessellator, double centerX, double centerY, double centerZ,
        Basis basis, double right, double up, double textureX, double textureY) {
        tessellator.addVertexWithUV(
            centerX + basis.rightX * right + basis.upX * up,
            centerY + basis.rightY * right + basis.upY * up,
            centerZ + basis.rightZ * right + basis.upZ * up,
            textureX,
            textureY);
    }

    private void captureFramebuffer(int x, int y, int width, int height) {
        if (capturedTexture < 0) {
            capturedTexture = GL11.glGenTextures();
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, capturedTexture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
        if (capturedWidth != width || capturedHeight != height) {
            capturedWidth = width;
            capturedHeight = height;
            GL11.glTexImage2D(
                GL11.GL_TEXTURE_2D,
                0,
                GL11.GL_RGBA8,
                width,
                height,
                0,
                GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE,
                (ByteBuffer) null);
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, x, y, width, height);
    }

    private static void configureRefractionState() {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void renderShockwave(Shockwave shockwave, double progress, FloatBuffer modelView,
        FloatBuffer projection, IntBuffer viewport) {
        // BlazeItFgt's 2D explosion grows directly with TTL; keeping size linear makes the
        // refraction read as a coherent travelling front instead of an easing UI animation.
        double radius = (INITIAL_RADIUS + (MAXIMUM_RADIUS - INITIAL_RADIUS) * progress) * shockwave.blastMultiplier;
        double envelope = Math.sqrt(1 - progress);
        if (radius <= 0 || envelope <= 0) {
            return;
        }

        double centerX = shockwave.x - RenderManager.renderPosX;
        double centerY = shockwave.y - RenderManager.renderPosY;
        double centerZ = shockwave.z - RenderManager.renderPosZ;
        Basis basis = Basis.facingViewer(centerX, centerY, centerZ);
        if (basis == null) {
            return;
        }
        renderSphere(
            centerX,
            centerY,
            centerZ,
            radius,
            envelope,
            shockwave.blastMultiplier,
            basis,
            modelView,
            projection,
            viewport);
    }

    private static void renderSphere(double centerX, double centerY, double centerZ, double radius, double envelope,
        double blastMultiplier, Basis basis, FloatBuffer modelView, FloatBuffer projection, IntBuffer viewport) {
        Tessellator tessellator = Tessellator.instance;
        FloatBuffer projectedPosition = BufferUtils.createFloatBuffer(3);
        float[] textureCoordinates = new float[2];
        tessellator.startDrawingQuads();
        for (int latitude = 0; latitude < LATITUDE_SEGMENTS; latitude++) {
            SphereLayer inner = sphereLayer(latitude / (double) LATITUDE_SEGMENTS, radius, envelope, blastMultiplier);
            SphereLayer outer = sphereLayer(
                (latitude + 1) / (double) LATITUDE_SEGMENTS,
                radius,
                envelope,
                blastMultiplier);
            for (int longitude = 0; longitude < LONGITUDE_SEGMENTS; longitude++) {
                double firstAngle = longitude * Math.PI * 2 / LONGITUDE_SEGMENTS;
                double secondAngle = (longitude + 1) * Math.PI * 2 / LONGITUDE_SEGMENTS;
                addRefractedVertex(
                    tessellator,
                    centerX,
                    centerY,
                    centerZ,
                    inner,
                    firstAngle,
                    basis,
                    modelView,
                    projection,
                    viewport,
                    projectedPosition,
                    textureCoordinates);
                addRefractedVertex(
                    tessellator,
                    centerX,
                    centerY,
                    centerZ,
                    outer,
                    firstAngle,
                    basis,
                    modelView,
                    projection,
                    viewport,
                    projectedPosition,
                    textureCoordinates);
                addRefractedVertex(
                    tessellator,
                    centerX,
                    centerY,
                    centerZ,
                    outer,
                    secondAngle,
                    basis,
                    modelView,
                    projection,
                    viewport,
                    projectedPosition,
                    textureCoordinates);
                addRefractedVertex(
                    tessellator,
                    centerX,
                    centerY,
                    centerZ,
                    inner,
                    secondAngle,
                    basis,
                    modelView,
                    projection,
                    viewport,
                    projectedPosition,
                    textureCoordinates);
            }
        }
        tessellator.draw();
    }

    private static SphereLayer sphereLayer(double latitudeProgress, double radius, double envelope,
        double blastMultiplier) {
        double latitude = latitudeProgress * Math.PI / 2;
        double profile = Math.sin(latitudeProgress * Math.PI);
        double sampleRadius = radius - 0.28 * blastMultiplier * envelope * profile;
        float alpha = (float) (0.62 * envelope * profile);
        return new SphereLayer(latitude, radius, sampleRadius, alpha);
    }

    private static void addRefractedVertex(Tessellator tessellator, double centerX, double centerY, double centerZ,
        SphereLayer layer, double angle, Basis basis, FloatBuffer modelView, FloatBuffer projection, IntBuffer viewport,
        FloatBuffer projectedPosition, float[] textureCoordinates) {
        double cosine = Math.cos(angle);
        double sine = Math.sin(angle);
        double radial = Math.sin(layer.latitude);
        double forward = Math.cos(layer.latitude);
        double normalX = basis.rightX * cosine * radial + basis.upX * sine * radial + basis.towardX * forward;
        double normalY = basis.rightY * cosine * radial + basis.upY * sine * radial + basis.towardY * forward;
        double normalZ = basis.rightZ * cosine * radial + basis.upZ * sine * radial + basis.towardZ * forward;
        double geometryX = centerX + normalX * layer.geometryRadius;
        double geometryY = centerY + normalY * layer.geometryRadius;
        double geometryZ = centerZ + normalZ * layer.geometryRadius;
        double sampleX = centerX + normalX * layer.sampleRadius;
        double sampleY = centerY + normalY * layer.sampleRadius;
        double sampleZ = centerZ + normalZ * layer.sampleRadius;
        project(sampleX, sampleY, sampleZ, modelView, projection, viewport, projectedPosition, textureCoordinates);
        tessellator.setColorRGBA_F(1, 1, 1, layer.alpha);
        tessellator.addVertexWithUV(geometryX, geometryY, geometryZ, textureCoordinates[0], textureCoordinates[1]);
    }

    private static void project(double x, double y, double z, FloatBuffer modelView, FloatBuffer projection,
        IntBuffer viewport, FloatBuffer projectedPosition, float[] textureCoordinates) {
        modelView.rewind();
        projection.rewind();
        viewport.rewind();
        projectedPosition.clear();
        if (!GLU.gluProject((float) x, (float) y, (float) z, modelView, projection, viewport, projectedPosition)) {
            textureCoordinates[0] = 0;
            textureCoordinates[1] = 0;
            return;
        }
        float width = viewport.get(2);
        float height = viewport.get(3);
        float textureX = (projectedPosition.get(0) - viewport.get(0)) / width;
        float textureY = (projectedPosition.get(1) - viewport.get(1)) / height;
        textureCoordinates[0] = clamp(textureX, 0, 1);
        textureCoordinates[1] = clamp(textureY, 0, 1);
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static final class Shockwave {

        private final World world;
        private final double x;
        private final double y;
        private final double z;
        private final float blastMultiplier;
        private final long startTick;

        private Shockwave(World world, double x, double y, double z, float blastMultiplier, long startTick) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.blastMultiplier = blastMultiplier;
            this.startTick = startTick;
        }
    }

    private static final class Flash {

        private final World world;
        private final double x;
        private final double y;
        private final double z;
        private final float red;
        private final float green;
        private final float blue;
        private final float scale;
        private final long startTick;

        private Flash(World world, double x, double y, double z, float red, float green, float blue, float scale,
            long startTick) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.scale = scale;
            this.startTick = startTick;
        }
    }

    private static final class SphereLayer {

        private final double latitude;
        private final double geometryRadius;
        private final double sampleRadius;
        private final float alpha;

        private SphereLayer(double latitude, double geometryRadius, double sampleRadius, float alpha) {
            this.latitude = latitude;
            this.geometryRadius = geometryRadius;
            this.sampleRadius = sampleRadius;
            this.alpha = alpha;
        }
    }

    private static final class Basis {

        private final double rightX;
        private final double rightY;
        private final double rightZ;
        private final double upX;
        private final double upY;
        private final double upZ;
        private final double towardX;
        private final double towardY;
        private final double towardZ;

        private Basis(double rightX, double rightY, double rightZ, double upX, double upY, double upZ, double towardX,
            double towardY, double towardZ) {
            this.rightX = rightX;
            this.rightY = rightY;
            this.rightZ = rightZ;
            this.upX = upX;
            this.upY = upY;
            this.upZ = upZ;
            this.towardX = towardX;
            this.towardY = towardY;
            this.towardZ = towardZ;
        }

        private static Basis facingViewer(double centerX, double centerY, double centerZ) {
            double distance = Math.sqrt(centerX * centerX + centerY * centerY + centerZ * centerZ);
            if (distance < 1.0E-4) {
                return null;
            }
            double towardX = -centerX / distance;
            double towardY = -centerY / distance;
            double towardZ = -centerZ / distance;
            double horizontalLength = Math.sqrt(towardX * towardX + towardZ * towardZ);
            double rightX;
            double rightY = 0;
            double rightZ;
            if (horizontalLength < 1.0E-4) {
                rightX = 1;
                rightZ = 0;
            } else {
                rightX = towardZ / horizontalLength;
                rightZ = -towardX / horizontalLength;
            }
            double upX = towardY * rightZ - towardZ * rightY;
            double upY = towardZ * rightX - towardX * rightZ;
            double upZ = towardX * rightY - towardY * rightX;
            return new Basis(rightX, rightY, rightZ, upX, upY, upZ, towardX, towardY, towardZ);
        }
    }

    private FirebombShockwaves() {}
}
