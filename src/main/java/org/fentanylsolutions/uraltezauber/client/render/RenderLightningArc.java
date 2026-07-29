package org.fentanylsolutions.uraltezauber.client.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.client.entity.EntityLightningArcFX;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderLightningArc extends Render {

    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final double MAX_SEGMENT_LENGTH = 0.6;
    private static final double VERTEX_JITTER = 0.18;
    private static final float FORK_CHANCE = 0.3F;
    private static final double BASE_HALF_WIDTH = 0.04 * 2.4;

    public RenderLightningArc() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityLightningArcFX arc = (EntityLightningArcFX) entity;
        Vec3 end = arc.getRenderEnd(partialTicks);
        double endX = end.xCoord - arc.posX;
        double endY = end.yCoord - arc.posY;
        double endZ = end.zCoord - arc.posZ;
        double length = Math.sqrt(endX * endX + endY * endY + endZ * endZ);
        if (length < 0.001) {
            return;
        }

        Random random = new Random(arc.getVisualSeed() + arc.ticksExisted);
        int segmentCount = Math.max(1, (int) Math.round(length / MAX_SEGMENT_LENGTH));
        List<Vec3> points = createMainPath(random, endX, endY, endZ, segmentCount);
        List<Vec3[]> forks = createForks(random, points, endX / length, endY / length, endZ / length);

        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);

        drawLayer(points, forks, x, y, z, BASE_HALF_WIDTH, 0.2F, 0.6F, 1, 0.3F);
        drawLayer(points, forks, x, y, z, BASE_HALF_WIDTH * 0.6, 0.6F, 0.8F, 1, 0.65F);
        drawLayer(points, forks, x, y, z, BASE_HALF_WIDTH * 0.25, 1, 1, 1, 1);

        GL11.glPopAttrib();
        GL11.glPopMatrix();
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

    private static void drawLayer(List<Vec3> points, List<Vec3[]> forks, double renderX, double renderY, double renderZ,
        double halfWidth, float red, float green, float blue, float alpha) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(FULL_BRIGHTNESS);
        tessellator.setColorRGBA_F(red, green, blue, alpha);
        for (int index = 0; index < points.size() - 1; index++) {
            drawRibbon(tessellator, points.get(index), points.get(index + 1), renderX, renderY, renderZ, halfWidth);
        }

        for (Vec3[] fork : forks) {
            drawRibbon(tessellator, fork[0], fork[1], renderX, renderY, renderZ, halfWidth * 0.75);
        }
        tessellator.draw();
    }

    private static void drawRibbon(Tessellator tessellator, Vec3 start, Vec3 end, double renderX, double renderY,
        double renderZ, double halfWidth) {
        double segmentX = end.xCoord - start.xCoord;
        double segmentY = end.yCoord - start.yCoord;
        double segmentZ = end.zCoord - start.zCoord;
        double midpointX = (start.xCoord + end.xCoord) / 2;
        double midpointY = (start.yCoord + end.yCoord) / 2;
        double midpointZ = (start.zCoord + end.zCoord) / 2;
        double viewX = -renderX - midpointX;
        double viewY = -renderY - midpointY;
        double viewZ = -renderZ - midpointZ;

        double sideX = segmentY * viewZ - segmentZ * viewY;
        double sideY = segmentZ * viewX - segmentX * viewZ;
        double sideZ = segmentX * viewY - segmentY * viewX;
        double sideLength = Math.sqrt(sideX * sideX + sideY * sideY + sideZ * sideZ);
        if (sideLength < 0.0001) {
            sideX = -segmentZ;
            sideY = 0;
            sideZ = segmentX;
            sideLength = Math.sqrt(sideX * sideX + sideZ * sideZ);
        }
        if (sideLength < 0.0001) {
            sideX = halfWidth;
            sideY = 0;
            sideZ = 0;
        } else {
            sideX = sideX / sideLength * halfWidth;
            sideY = sideY / sideLength * halfWidth;
            sideZ = sideZ / sideLength * halfWidth;
        }

        tessellator.addVertex(start.xCoord - sideX, start.yCoord - sideY, start.zCoord - sideZ);
        tessellator.addVertex(start.xCoord + sideX, start.yCoord + sideY, start.zCoord + sideZ);
        tessellator.addVertex(end.xCoord + sideX, end.yCoord + sideY, end.zCoord + sideZ);
        tessellator.addVertex(end.xCoord - sideX, end.yCoord - sideY, end.zCoord - sideZ);
    }

    private static double jitter(Random random) {
        return (random.nextDouble() * 2 - 1) * VERTEX_JITTER;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
