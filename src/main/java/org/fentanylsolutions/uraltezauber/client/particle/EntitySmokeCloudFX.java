package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntitySmokeCloudFX extends EntityFX {

    private static final int FULL_BRIGHTNESS = 0xF000F0;

    private final Cloud[] clouds;

    EntitySmokeCloudFX(World world, double x, double y, double z, IIcon[] textures, int count, double spread) {
        super(world, x, y, z);
        clouds = new Cloud[count];
        particleMaxAge = 0;
        Random random = world.rand;
        for (int index = 0; index < count; index++) {
            double[] position = randomPointInSphere(random, x, y, z, spread);
            int maxAge = 80 + random.nextInt(12);
            clouds[index] = new Cloud(
                position[0],
                position[1],
                position[2],
                textures[random.nextInt(textures.length)],
                random.nextFloat() * 0.1F + 0.1F,
                (random.nextFloat() * 0.5F + 0.5F) * 1.2F,
                maxAge);
            particleMaxAge = Math.max(particleMaxAge, maxAge);
        }
        float bounds = (float) (spread * 2 + 2);
        setSize(bounds, bounds);
        yOffset = bounds / 2;
        setPosition(x, y, z);
        noClip = true;
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);

        Arrays.sort(
            clouds,
            Comparator.comparingDouble(EntitySmokeCloudFX::distanceFromCameraSquared)
                .reversed());

        Minecraft.getMinecraft().renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        try {
            tessellator.startDrawingQuads();
            tessellator.setBrightness(FULL_BRIGHTNESS);
            for (Cloud cloud : clouds) {
                float alpha = cloud.getAlpha(particleAge);
                if (alpha <= 0) {
                    continue;
                }
                renderCloud(tessellator, cloud, alpha, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
            }
            tessellator.draw();
        } finally {
            GL11.glDepthMask(depthMask);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL11.GL_DEPTH_TEST, depthTest);
            setEnabled(GL11.GL_BLEND, blending);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    @Override
    public int getFXLayer() {
        return 3;
    }

    private static void renderCloud(Tessellator tessellator, Cloud cloud, float alpha, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {
        float x = (float) (cloud.x - interpPosX);
        float y = (float) (cloud.y - interpPosY);
        float z = (float) (cloud.z - interpPosZ);
        IIcon texture = cloud.texture;
        tessellator.setColorRGBA_F(cloud.brightness, cloud.brightness, cloud.brightness, alpha);
        tessellator.addVertexWithUV(
            x - rotationX * cloud.scale - rotationXY * cloud.scale,
            y - rotationZ * cloud.scale,
            z - rotationYZ * cloud.scale - rotationXZ * cloud.scale,
            texture.getMaxU(),
            texture.getMaxV());
        tessellator.addVertexWithUV(
            x - rotationX * cloud.scale + rotationXY * cloud.scale,
            y + rotationZ * cloud.scale,
            z - rotationYZ * cloud.scale + rotationXZ * cloud.scale,
            texture.getMaxU(),
            texture.getMinV());
        tessellator.addVertexWithUV(
            x + rotationX * cloud.scale + rotationXY * cloud.scale,
            y + rotationZ * cloud.scale,
            z + rotationYZ * cloud.scale + rotationXZ * cloud.scale,
            texture.getMinU(),
            texture.getMinV());
        tessellator.addVertexWithUV(
            x + rotationX * cloud.scale - rotationXY * cloud.scale,
            y - rotationZ * cloud.scale,
            z + rotationYZ * cloud.scale - rotationXZ * cloud.scale,
            texture.getMinU(),
            texture.getMaxV());
    }

    private static double distanceFromCameraSquared(Cloud cloud) {
        double x = cloud.x - interpPosX;
        double y = cloud.y - interpPosY;
        double z = cloud.z - interpPosZ;
        return x * x + y * y + z * z;
    }

    private static double[] randomPointInSphere(Random random, double x, double y, double z, double radius) {
        if (radius <= 0) {
            return new double[] { x, y, z };
        }
        double offsetX;
        double offsetY;
        double offsetZ;
        do {
            offsetX = random.nextDouble() * 2 - 1;
            offsetY = random.nextDouble() * 2 - 1;
            offsetZ = random.nextDouble() * 2 - 1;
        } while (offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ > 1);
        return new double[] { x + offsetX * radius, y + offsetY * radius, z + offsetZ * radius };
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }

    private static final class Cloud {

        private final double x;
        private final double y;
        private final double z;
        private final IIcon texture;
        private final float brightness;
        private final float scale;
        private final int maxAge;

        private Cloud(double x, double y, double z, IIcon texture, float brightness, float scale, int maxAge) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.texture = texture;
            this.brightness = brightness;
            this.scale = scale;
            this.maxAge = maxAge;
        }

        private float getAlpha(int age) {
            float fadeTicks = maxAge * 0.3F;
            return Math.max(0, Math.min(1, Math.min(age / fadeTicks, (maxAge - age) / fadeTicks)));
        }
    }
}
