package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.SoftProjectileRenderPass;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntitySmokeCloudFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    private final Cloud[] clouds;
    private float viewRotationX;
    private float viewRotationZ;
    private float viewRotationYZ;
    private float viewRotationXY;
    private float viewRotationXZ;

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
        viewRotationX = rotationX;
        viewRotationZ = rotationZ;
        viewRotationYZ = rotationYZ;
        viewRotationXY = rotationXY;
        viewRotationXZ = rotationXZ;
        SoftProjectileRenderPass.INSTANCE.enqueue(this, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partialTicks) {
        // Water and clouds have already rendered. Test against the finished scene's depth without
        // letting translucent smoke texels write a cutout. The common pass also restores GL state.
        // Use the same current-frame camera origin for sorting and geometry, not EntityFX's globals,
        // which can still belong to the preceding frame when the old layer-3 callback runs.
        double cameraX = RenderManager.renderPosX;
        double cameraY = RenderManager.renderPosY;
        double cameraZ = RenderManager.renderPosZ;
        sortClouds(
            clouds,
            cameraX,
            cameraY,
            cameraZ,
            -viewRotationYZ * viewRotationZ,
            viewRotationYZ * viewRotationXY - viewRotationX * viewRotationXZ,
            viewRotationX * viewRotationZ);
        Minecraft.getMinecraft().renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        for (Cloud cloud : clouds) {
            float alpha = cloud.getAlpha(particleAge + partialTicks);
            if (alpha <= 0) {
                continue;
            }
            renderCloud(
                tessellator,
                cloud,
                alpha,
                cameraX,
                cameraY,
                cameraZ,
                viewRotationX,
                viewRotationZ,
                viewRotationYZ,
                viewRotationXY,
                viewRotationXZ);
        }
        tessellator.draw();
    }

    @Override
    public int getFXLayer() {
        // No standalone GL drawing remains here; use the normal particle camera basis (also in front view).
        return 0;
    }

    private static void renderCloud(Tessellator tessellator, Cloud cloud, float alpha, double cameraX, double cameraY,
        double cameraZ, float rotationX, float rotationZ, float rotationYZ, float rotationXY, float rotationXZ) {
        float x = (float) (cloud.x - cameraX);
        float y = (float) (cloud.y - cameraY);
        float z = (float) (cloud.z - cameraZ);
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

    static void sortClouds(Cloud[] clouds, double cameraX, double cameraY, double cameraZ, double forwardX,
        double forwardY, double forwardZ) {
        for (Cloud cloud : clouds) {
            cloud.depth = (cloud.x - cameraX) * forwardX + (cloud.y - cameraY) * forwardY
                + (cloud.z - cameraZ) * forwardZ;
        }
        // The camera-facing planes are parallel: view depth, not radial distance, gives their order.
        // Reuse the same small array; insertion sort is cheap for its nearly-sorted successive frames.
        for (int index = 1; index < clouds.length; index++) {
            Cloud cloud = clouds[index];
            int before = index - 1;
            while (before >= 0 && clouds[before].depth < cloud.depth) {
                clouds[before + 1] = clouds[before--];
            }
            clouds[before + 1] = cloud;
        }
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

    static final class Cloud {

        private final double x;
        private final double y;
        private final double z;
        private final IIcon texture;
        private final float brightness;
        private final float scale;
        private final int maxAge;
        private double depth;

        Cloud(double x, double y, double z, IIcon texture, float brightness, float scale, int maxAge) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.texture = texture;
            this.brightness = brightness;
            this.scale = scale;
            this.maxAge = maxAge;
        }

        float getAlpha(float age) {
            float fadeTicks = maxAge * 0.3F;
            return Math.max(0, Math.min(1, Math.min(age / fadeTicks, (maxAge - age) / fadeTicks)));
        }
    }
}
