package industries.angelic.uraltezauber.client.render;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import com.github.bsideup.jabel.Desugar;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.clairvoyance.ClairvoyancePath;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** The official looping, wall-visible path particles, in Clairvoyance's colour, rendered in one bounded batch. */
@SideOnly(Side.CLIENT)
public final class ClairvoyancePathEffects {

    public static final ClairvoyancePathEffects INSTANCE = new ClairvoyancePathEffects();

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/particle/path.png");
    private static final int MOVEMENT_INTERVAL = 45;
    private static final int MAX_ACTIVE_PATHS = 32;
    private static final float PARTICLE_HALF_SIZE = 0.125F;

    private final Deque<PathEffect> paths = new ArrayDeque<>();

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    public static void spawn(ClairvoyancePath path, int durationTicks) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || path == null || durationTicks <= 0) {
            return;
        }
        while (INSTANCE.paths.size() >= MAX_ACTIVE_PATHS) {
            INSTANCE.paths.removeFirst();
        }
        INSTANCE.paths.addLast(new PathEffect(world, createMarkers(path), world.getTotalWorldTime(), durationTicks));
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            paths.clear();
            return;
        }
        double now = world.getTotalWorldTime() + event.partialTicks;
        Iterator<PathEffect> iterator = paths.iterator();
        while (iterator.hasNext()) {
            PathEffect path = iterator.next();
            double age = now - path.startTick;
            if (path.world != world || age < 0 || age >= path.durationTicks) {
                iterator.remove();
            }
        }
        if (paths.isEmpty()) {
            return;
        }

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glAlphaFunc(GL11.GL_GREATER, 1 / 255F);
            minecraft.getTextureManager()
                .bindTexture(TEXTURE);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.setBrightness(15728880);
            for (PathEffect path : paths) {
                renderPath(tessellator, path, now - path.startTick);
            }
            tessellator.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static void renderPath(Tessellator tessellator, PathEffect path, double age) {
        float alpha = 1;
        if (age > path.durationTicks / 2.0) {
            alpha = (float) Math.max(0, 1 - 2 * ((age - path.durationTicks / 2.0) / path.durationTicks));
        }
        double movementAge = age % MOVEMENT_INTERVAL;
        for (Marker marker : path.markers) {
            double x = marker.x + marker.velocityX * movementAge - RenderManager.renderPosX;
            double y = marker.y + marker.velocityY * movementAge - RenderManager.renderPosY;
            double z = marker.z + marker.velocityZ * movementAge - RenderManager.renderPosZ;
            tessellator.setColorRGBA_F(marker.red, marker.green, marker.blue, alpha);
            addBillboard(tessellator, x, y, z);
        }
    }

    private static void addBillboard(Tessellator tessellator, double x, double y, double z) {
        float rightX = ActiveRenderInfo.rotationX * PARTICLE_HALF_SIZE;
        float rightZ = ActiveRenderInfo.rotationZ * PARTICLE_HALF_SIZE;
        float upX = ActiveRenderInfo.rotationYZ * PARTICLE_HALF_SIZE;
        float upY = ActiveRenderInfo.rotationXZ * PARTICLE_HALF_SIZE;
        float upZ = ActiveRenderInfo.rotationXY * PARTICLE_HALF_SIZE;
        tessellator.addVertexWithUV(x - rightX - upX, y - upY, z - rightZ - upZ, 1, 1);
        tessellator.addVertexWithUV(x - rightX + upX, y + upY, z - rightZ + upZ, 1, 0);
        tessellator.addVertexWithUV(x + rightX + upX, y + upY, z + rightZ + upZ, 0, 0);
        tessellator.addVertexWithUV(x + rightX - upX, y - upY, z + rightZ - upZ, 0, 1);
    }

    private static List<Marker> createMarkers(ClairvoyancePath path) {
        List<ClairvoyancePath.Point> points = path.points();
        List<Marker> markers = new ArrayList<>((points.size() + 1) / 2 + 1);
        float[] colour = SpellColours.colour(SpellIds.CLAIRVOYANCE);
        int last = points.size() - 1;
        for (int index = 0; index < last; index += 2) {
            ClairvoyancePath.Point point = points.get(index);
            ClairvoyancePath.Point next = points.get(Math.min(index + 2, last));
            markers.add(
                new Marker(
                    point.x() + 0.5,
                    point.y() + 0.5,
                    point.z() + 0.5,
                    (next.x() - point.x()) / (double) MOVEMENT_INTERVAL,
                    (next.y() - point.y()) / (double) MOVEMENT_INTERVAL,
                    (next.z() - point.z()) / (double) MOVEMENT_INTERVAL,
                    colour[0],
                    colour[1],
                    colour[2]));
        }
        ClairvoyancePath.Point destination = points.get(last);
        markers.add(new Marker(destination.x() + 0.5, destination.y() + 0.5, destination.z() + 0.5, 0, 0, 0, 1, 1, 1));
        return markers;
    }

    @Desugar
    private record Marker(double x, double y, double z, double velocityX, double velocityY, double velocityZ, float red,
        float green, float blue) {}

    @Desugar
    private record PathEffect(World world, List<Marker> markers, long startTick, int durationTicks) {}

    private ClairvoyancePathEffects() {}
}
