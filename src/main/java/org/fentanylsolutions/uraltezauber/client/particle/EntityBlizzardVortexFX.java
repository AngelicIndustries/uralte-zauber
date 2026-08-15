package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.ShaderPackCompatibility;
import org.fentanylsolutions.uraltezauber.common.entity.EntityBlizzard;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** One sorted translucent/depth pass for every sprite in a Blizzard vortex. */
@SideOnly(Side.CLIENT)
final class EntityBlizzardVortexFX extends EntityFX {

    private static final int SNOW_PER_TICK = 6;
    private static final int CLOUDS_PER_TICK = 3;
    private static final float COLOR_ALPHA_THRESHOLD = 1F / 255F;
    private static final float DEPTH_ALPHA_THRESHOLD = 0.1F;
    private static final float MAXIMUM_CLOUD_RADIUS = 1.2F;

    private final EntityBlizzard blizzard;
    private final List<Sprite> sprites = new ArrayList<>();

    EntityBlizzardVortexFX(EntityBlizzard blizzard) {
        super(blizzard.worldObj, blizzard.posX, blizzard.posY, blizzard.posZ);
        this.blizzard = blizzard;
        particleMaxAge = Integer.MAX_VALUE;
        noClip = true;
        ignoreFrustumCheck = true;
        setSize(
            (float) (blizzard.getEffectRadius() * 2 + MAXIMUM_CLOUD_RADIUS * 2),
            blizzard.height + MAXIMUM_CLOUD_RADIUS * 2);
        yOffset = MAXIMUM_CLOUD_RADIUS;
        setPosition(blizzard.posX, blizzard.posY, blizzard.posZ);
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (blizzard.isDead || blizzard.worldObj != worldObj) {
            setDead();
            return;
        }
        setPosition(blizzard.posX, blizzard.posY, blizzard.posZ);
        Iterator<Sprite> iterator = sprites.iterator();
        while (iterator.hasNext()) {
            Sprite sprite = iterator.next();
            sprite.tick();
            if (sprite.age >= sprite.maxAge) {
                iterator.remove();
            }
        }
        spawnSnow();
        spawnClouds();
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {
        if (sprites.isEmpty() || ShaderPackCompatibility.isShadowPass()) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        updateCameraPosition(minecraft.renderViewEntity, partialTicks);
        sprites.sort(Comparator.comparingDouble(sprite -> -sprite.distanceFromCameraSquared(partialTicks)));
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);
        int alphaFunction = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        float alphaReference = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
        int depthFunction = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        int boundTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

        minecraft.renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        try {
            // Blend the complete vortex before any cloud can occlude another.
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glAlphaFunc(GL11.GL_GREATER, COLOR_ALPHA_THRESHOLD);
            draw(tessellator, partialTicks, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ, false);

            // Water renders after particles in 1.7. Write only the completed
            // vortex's visible texels so water cannot shine through it.
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glAlphaFunc(GL11.GL_GREATER, DEPTH_ALPHA_THRESHOLD);
            GL11.glColorMask(false, false, false, false);
            GL11.glDepthMask(true);
            draw(tessellator, partialTicks, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ, true);
        } finally {
            GL11.glColorMask(true, true, true, true);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, boundTexture);
            GL11.glBlendFunc(blendSource, blendDestination);
            GL11.glAlphaFunc(alphaFunction, alphaReference);
            GL11.glDepthFunc(depthFunction);
            GL11.glDepthMask(depthMask);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL11.GL_DEPTH_TEST, depthTest);
            setEnabled(GL11.GL_BLEND, blending);
            setEnabled(GL11.GL_ALPHA_TEST, alphaTest);
            setEnabled(GL11.GL_CULL_FACE, culling);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    @Override
    public int getFXLayer() {
        return 3;
    }

    private void spawnSnow() {
        double radius = blizzard.getEffectRadius();
        for (int index = 0; index < SNOW_PER_TICK; index++) {
            IIcon icon = FrostRayEffects.randomSnowIcon(worldObj);
            if (icon == null) {
                return;
            }
            float red = 0.9F + 0.1F * rand.nextFloat();
            float green = 0.95F + 0.05F * rand.nextFloat();
            sprites.add(
                new Sprite(
                    blizzard.posX,
                    blizzard.posY + rand.nextDouble() * blizzard.height,
                    blizzard.posZ,
                    0.5 + rand.nextDouble() * Math.max(0, radius - 0.5),
                    randomSignedSpeed(0.1, 0.05),
                    rand.nextDouble() * Math.PI * 2,
                    100,
                    (rand.nextFloat() * 0.5F + 0.5F) * 0.24F,
                    red,
                    green,
                    1,
                    icon,
                    false));
        }
    }

    private void spawnClouds() {
        double radius = blizzard.getEffectRadius();
        for (int index = 0; index < CLOUDS_PER_TICK; index++) {
            IIcon icon = SmokeBombEffects.randomCloudIcon(worldObj);
            if (icon == null) {
                return;
            }
            sprites.add(
                new Sprite(
                    blizzard.posX,
                    blizzard.posY + rand.nextDouble() * Math.max(0, blizzard.height - 0.5),
                    blizzard.posZ,
                    0.5 + rand.nextDouble() * Math.max(0, radius - 1),
                    randomSignedSpeed(0.05, 0.02),
                    rand.nextDouble() * Math.PI * 2,
                    48 + rand.nextInt(12),
                    (rand.nextFloat() * 0.5F + 0.5F) * 1.2F,
                    1,
                    1,
                    1,
                    icon,
                    true));
        }
    }

    private double randomSignedSpeed(double minimum, double variation) {
        return (rand.nextBoolean() ? 1 : -1) * (minimum + variation * rand.nextDouble());
    }

    private void draw(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ, float rotationYZ,
        float rotationXY, float rotationXZ, boolean depthOnly) {
        tessellator.startDrawingQuads();
        for (Sprite sprite : sprites) {
            sprite.append(
                tessellator,
                worldObj,
                partialTicks,
                rotationX,
                rotationZ,
                rotationYZ,
                rotationXY,
                rotationXZ,
                depthOnly);
        }
        tessellator.draw();
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }

    private static void updateCameraPosition(Entity camera, float partialTicks) {
        if (camera == null) {
            return;
        }
        interpPosX = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partialTicks;
        interpPosY = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partialTicks;
        interpPosZ = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partialTicks;
    }

    private static final class Sprite {

        private final double centreX;
        private final double y;
        private final double centreZ;
        private final double radius;
        private final double angularSpeed;
        private final int maxAge;
        private final float scale;
        private final float red;
        private final float green;
        private final float blue;
        private final IIcon icon;
        private final boolean fading;
        private int age;
        private double previousAngle;
        private double angle;

        private Sprite(double centreX, double y, double centreZ, double radius, double angularSpeed,
            double initialAngle, int maxAge, float scale, float red, float green, float blue, IIcon icon,
            boolean fading) {
            this.centreX = centreX;
            this.y = y;
            this.centreZ = centreZ;
            this.radius = radius;
            this.angularSpeed = angularSpeed * Math.PI * 2;
            this.maxAge = maxAge;
            this.scale = scale;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.icon = icon;
            this.fading = fading;
            angle = initialAngle;
            previousAngle = angle;
        }

        private void tick() {
            age++;
            previousAngle = angle;
            angle += angularSpeed;
        }

        private double distanceFromCameraSquared(float partialTicks) {
            double renderedAngle = previousAngle + (angle - previousAngle) * partialTicks;
            double x = centreX - radius * Math.cos(renderedAngle) - interpPosX;
            double renderedY = y - interpPosY;
            double z = centreZ + radius * Math.sin(renderedAngle) - interpPosZ;
            return x * x + renderedY * renderedY + z * z;
        }

        private void append(Tessellator tessellator, World world, float partialTicks, float rotationX, float rotationZ,
            float rotationYZ, float rotationXY, float rotationXZ, boolean depthOnly) {
            float alpha = alpha();
            if (alpha <= 0) {
                return;
            }
            double renderedAngle = previousAngle + (angle - previousAngle) * partialTicks;
            float x = (float) (centreX - radius * Math.cos(renderedAngle) - interpPosX);
            float renderedY = (float) (y - interpPosY);
            float z = (float) (centreZ + radius * Math.sin(renderedAngle) - interpPosZ);
            int brightness = world.getLightBrightnessForSkyBlocks(
                MathHelper.floor_double(x + interpPosX),
                MathHelper.floor_double(renderedY + interpPosY),
                MathHelper.floor_double(z + interpPosZ),
                0);
            tessellator.setBrightness(brightness);
            tessellator.setColorRGBA_F(depthOnly ? 1 : red, depthOnly ? 1 : green, depthOnly ? 1 : blue, alpha);
            tessellator.addVertexWithUV(
                x - rotationX * scale - rotationXY * scale,
                renderedY - rotationZ * scale,
                z - rotationYZ * scale - rotationXZ * scale,
                icon.getMaxU(),
                icon.getMaxV());
            tessellator.addVertexWithUV(
                x - rotationX * scale + rotationXY * scale,
                renderedY + rotationZ * scale,
                z - rotationYZ * scale + rotationXZ * scale,
                icon.getMaxU(),
                icon.getMinV());
            tessellator.addVertexWithUV(
                x + rotationX * scale + rotationXY * scale,
                renderedY + rotationZ * scale,
                z + rotationYZ * scale + rotationXZ * scale,
                icon.getMinU(),
                icon.getMinV());
            tessellator.addVertexWithUV(
                x + rotationX * scale - rotationXY * scale,
                renderedY - rotationZ * scale,
                z + rotationYZ * scale - rotationXZ * scale,
                icon.getMinU(),
                icon.getMaxV());
        }

        private float alpha() {
            if (!fading) {
                return 1;
            }
            float fadeTime = maxAge * 0.3F;
            return Math.max(0, Math.min(1, Math.min(age / fadeTime, (maxAge - age) / fadeTime)));
        }
    }
}
