package industries.angelic.uraltezauber.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;
import industries.angelic.uraltezauber.common.entity.EntityStormcloud;

@SideOnly(Side.CLIENT)
final class EntitySmokeCloudFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    /**
     * How much more see-through a cloud turns at full grey, as one a sneaking click would let go: dim already, its grey
     * shows little.
     */
    private static final float CLOUD_FADE = 0.9F;

    private final Cloud[] clouds;
    private final boolean orbitingFrost;
    private float viewRotationX;
    private float viewRotationZ;
    /** The construct that keeps raising this cloud, if any, whose look it shares. */
    private final Entity source;
    private float viewRotationYZ;
    private float viewRotationXY;
    private float viewRotationXZ;

    EntitySmokeCloudFX(World world, double x, double y, double z, IIcon[] textures, int count, double spread) {
        this(world, x, y, z, textures, count, spread, false);
    }

    EntitySmokeCloudFX(World world, double x, double y, double z, IIcon[] textures, int count, double spread,
        boolean frost) {
        this(world, x, y, z, textures, count, spread, frost, false);
    }

    EntitySmokeCloudFX(World world, double x, double y, double z, IIcon[] textures, int count, double spread,
        boolean frost, boolean storm) {
        this(world, x, y, z, textures, count, spread, frost, storm, null);
    }

    EntitySmokeCloudFX(World world, double x, double y, double z, IIcon[] textures, int count, double spread,
        boolean frost, boolean storm, Entity source) {
        super(world, x, y, z);
        this.source = source;
        orbitingFrost = frost;
        clouds = new Cloud[count];
        particleMaxAge = 0;
        Random random = world.rand;
        float strength = storm ? (float) Math.min(1.5, Math.max(0, spread / 3 - 1)) : 0;
        for (int index = 0; index < count; index++) {
            double[] position = randomPointInSphere(random, x, y, z, spread);
            if (frost) position[1] = y + random.nextDouble() * 2.5;
            float light = 1;
            if (storm && spread > 0) {
                // A level dark base, with lighter billows rising towards the middle.
                double dx = (position[0] - x) / spread, dz = (position[2] - z) / spread;
                double height = random.nextDouble() * (1 - .65 * (dx * dx + dz * dz));
                position[1] = y + height * (2.4 + 1.8 * strength);
                light = (float) (.19 - .045 * strength + .32 * height);
            }
            int maxAge = (frost ? 40 : storm ? 48 : 80) + random.nextInt(frost ? 20 : 12);
            clouds[index] = new Cloud(
                position[0],
                position[1],
                position[2],
                textures[random.nextInt(textures.length)],
                storm || frost ? light : random.nextFloat() * .1F + .1F,
                (random.nextFloat() * 0.5F + 0.5F) * (1.2F + .66F * strength),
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
        if (orbitingFrost) for (Cloud cloud : clouds) {
            double dx = cloud.initialX - posX, dz = cloud.initialZ - posZ;
            double angle = (particleAge + partialTicks) * 0.06 / Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
            cloud.x = posX + dx * Math.cos(angle) - dz * Math.sin(angle);
            cloud.z = posZ + dx * Math.sin(angle) + dz * Math.cos(angle);
        }
        float flash = 0;
        if (source instanceof EntityStormcloud storm) {
            flash = SmokeBombEffects.illumination(storm, partialTicks);
            // Carry the whole head with a pursuing storm, even the oldest wisps.
            double x = storm.lastTickPosX + (storm.posX - storm.lastTickPosX) * partialTicks;
            double z = storm.lastTickPosZ + (storm.posZ - storm.lastTickPosZ) * partialTicks;
            double angle = (particleAge + partialTicks) * .024;
            double c = Math.cos(angle), s = Math.sin(angle);
            for (Cloud cloud : clouds) {
                double dx = cloud.initialX - posX, dz = cloud.initialZ - posZ;
                cloud.x = x + dx * c - dz * s;
                cloud.z = z + dx * s + dz * c;
            }
        }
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
        float pulse = source == null ? 0 : industries.angelic.uraltezauber.client.render.DispelPreview.pulse(source);
        if (pulse > 0) {
            industries.angelic.uraltezauber.client.render.GreyPulse.begin(pulse, CLOUD_FADE);
            Minecraft.getMinecraft().renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        }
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
                flash,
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
        if (pulse > 0) industries.angelic.uraltezauber.client.render.GreyPulse.end();
    }

    @Override
    public int getFXLayer() {
        // No standalone GL drawing remains here; use the normal particle camera basis (also in front view).
        return 0;
    }

    private void renderCloud(Tessellator tessellator, Cloud cloud, float alpha, float flash, double cameraX,
        double cameraY, double cameraZ, float rotationX, float rotationZ, float rotationYZ, float rotationXY,
        float rotationXZ) {
        float x = (float) (cloud.x - cameraX);
        float y = (float) (cloud.y - cameraY);
        float z = (float) (cloud.z - cameraZ);
        IIcon texture = cloud.texture;
        float light = cloud.brightness;
        if (source instanceof EntityStormcloud) {
            tessellator
                .setColorRGBA_F(light * .88F + .63F * flash, light + .71F * flash, light * 1.19F + .83F * flash, alpha);
        } else tessellator.setColorRGBA_F(light, light, light, alpha);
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

        private double x;
        private final double y;
        private double z;
        private final double initialX, initialZ;
        private final IIcon texture;
        private final float brightness;
        private final float scale;
        private final int maxAge;
        private double depth;

        Cloud(double x, double y, double z, IIcon texture, float brightness, float scale, int maxAge) {
            this.x = x;
            initialX = x;
            this.y = y;
            this.z = z;
            initialZ = z;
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
