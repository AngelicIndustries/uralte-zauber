package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.block.Block;
import net.minecraft.client.particle.EntityDiggingFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Terrain fragment orbiting and translating with a Tornado construct. */
@SideOnly(Side.CLIENT)
final class EntityTornadoFX extends EntityDiggingFX {

    private float angle;
    private final double radius;
    private final double spinSpeed;
    private final double tornadoVelocityX;
    private final double tornadoVelocityZ;
    private final boolean fullBrightness;

    EntityTornadoFX(World world, int lifetime, double originX, double originZ, double radius, double y,
        double tornadoVelocityX, double tornadoVelocityZ, Block block, int metadata, int blockX, int blockY,
        int blockZ) {
        super(world, 0, 0, 0, 0, 0, 0, block, metadata);
        angle = rand.nextFloat() * (float) Math.PI * 2;
        double x = originX - MathHelper.cos(angle) * radius;
        double z = originZ + MathHelper.sin(angle) * radius;
        this.radius = radius;
        setPosition(x, y, z);
        prevPosX = x;
        prevPosY = y;
        prevPosZ = z;
        particleMaxAge = lifetime;
        noClip = true;
        applyColourMultiplier(blockX, blockY, blockZ);
        fullBrightness = block.getLightValue(world, blockX, blockY, blockZ) > 0;
        if (!fullBrightness) {
            particleRed *= 0.75F;
            particleGreen *= 0.75F;
            particleBlue *= 0.75F;
        }
        spinSpeed = rand.nextDouble() * 2 + 1;
        this.tornadoVelocityX = tornadoVelocityX;
        this.tornadoVelocityZ = tornadoVelocityZ;
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (particleAge++ >= particleMaxAge) {
            setDead();
        }

        double angularVelocity = Math.PI * 2 / 20 - spinSpeed / (20 * radius);
        angle += (float) angularVelocity;
        motionZ = radius * angularVelocity * MathHelper.cos(angle);
        motionX = radius * angularVelocity * MathHelper.sin(angle);
        moveEntity(motionX + tornadoVelocityX, 0, motionZ + tornadoVelocityZ);
        if (particleAge > particleMaxAge / 2) {
            particleAlpha = 1 - ((float) particleAge - particleMaxAge / 2F) / particleMaxAge;
        }
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return fullBrightness ? 15728880 : super.getBrightnessForRender(partialTicks);
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {
        float minU = (particleTextureIndexX + particleTextureJitterX / 4) / 16;
        float maxU = minU + 0.015609375F;
        float minV = (particleTextureIndexY + particleTextureJitterY / 4) / 16;
        float maxV = minV + 0.015609375F;
        if (particleIcon != null) {
            minU = particleIcon.getInterpolatedU(particleTextureJitterX / 4 * 16);
            maxU = particleIcon.getInterpolatedU((particleTextureJitterX + 1) / 4 * 16);
            minV = particleIcon.getInterpolatedV(particleTextureJitterY / 4 * 16);
            maxV = particleIcon.getInterpolatedV((particleTextureJitterY + 1) / 4 * 16);
        }

        float scale = 0.1F * particleScale;
        float x = (float) (prevPosX + (posX - prevPosX) * partialTicks - interpPosX);
        float y = (float) (prevPosY + (posY - prevPosY) * partialTicks - interpPosY);
        float z = (float) (prevPosZ + (posZ - prevPosZ) * partialTicks - interpPosZ);
        tessellator.setColorRGBA_F(particleRed, particleGreen, particleBlue, particleAlpha);
        tessellator.addVertexWithUV(
            x - rotationX * scale - rotationXY * scale,
            y - rotationZ * scale,
            z - rotationYZ * scale - rotationXZ * scale,
            maxU,
            maxV);
        tessellator.addVertexWithUV(
            x - rotationX * scale + rotationXY * scale,
            y + rotationZ * scale,
            z - rotationYZ * scale + rotationXZ * scale,
            maxU,
            minV);
        tessellator.addVertexWithUV(
            x + rotationX * scale + rotationXY * scale,
            y + rotationZ * scale,
            z + rotationYZ * scale + rotationXZ * scale,
            minU,
            minV);
        tessellator.addVertexWithUV(
            x + rotationX * scale - rotationXY * scale,
            y - rotationZ * scale,
            z + rotationYZ * scale - rotationXZ * scale,
            minU,
            maxV);
    }
}
