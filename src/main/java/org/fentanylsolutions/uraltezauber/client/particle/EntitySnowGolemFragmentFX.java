package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.uraltezauber.common.entity.EntitySnowGolemMinion;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Small snowman-material fragment attracted between the minion and a shell
 * around it, following Thaumcraft's infusion-particle motion.
 */
@SideOnly(Side.CLIENT)
final class EntitySnowGolemFragmentFX extends EntityFX {

    private static final double ARRIVAL_DISTANCE = 0.08;
    private static final double MAX_SPEED = 0.18;

    private final EntitySnowGolemMinion minion;
    private final double localTargetX;
    private final double localTargetY;
    private final double localTargetZ;
    private double anchorX;
    private double anchorY;
    private double anchorZ;

    EntitySnowGolemFragmentFX(EntitySnowGolemMinion minion, boolean arrival) {
        super(minion.worldObj, minion.posX, minion.boundingBox.minY, minion.posZ);
        this.minion = minion;
        anchorX = minion.posX;
        anchorY = minion.boundingBox.minY;
        anchorZ = minion.posZ;

        double localY = 0.08 + rand.nextDouble() * (minion.height - 0.12);
        double angle = rand.nextDouble() * Math.PI * 2;
        double surfaceRadius = radiusAt(localY);
        double surfaceX = Math.cos(angle) * surfaceRadius;
        double surfaceZ = Math.sin(angle) * surfaceRadius;
        double shellDistance = 0.75 + rand.nextDouble() * 0.65;
        double shellX = surfaceX + Math.cos(angle) * shellDistance;
        double shellY = localY + (rand.nextDouble() - 0.5) * 0.6;
        double shellZ = surfaceZ + Math.sin(angle) * shellDistance;

        double localStartX = arrival ? shellX : surfaceX;
        double localStartY = arrival ? shellY : localY;
        double localStartZ = arrival ? shellZ : surfaceZ;
        localTargetX = arrival ? surfaceX : shellX;
        localTargetY = arrival ? localY : shellY;
        localTargetZ = arrival ? surfaceZ : shellZ;
        setPosition(anchorX + localStartX, anchorY + localStartY, anchorZ + localStartZ);

        motionX = rand.nextGaussian() * 0.015;
        motionY = rand.nextGaussian() * 0.015;
        motionZ = rand.nextGaussian() * 0.015;
        particleMaxAge = 11 + rand.nextInt(7);
        particleScale = 0.45F + rand.nextFloat() * 0.3F;
        particleAlpha = 0.8F;
        particleGravity = 0;
        noClip = true;

        boolean pumpkin = localY > 1.32;
        setParticleIcon(pumpkin ? Blocks.pumpkin.getIcon(2, 0) : Blocks.snow.getIcon(1, 0));
        if (pumpkin) {
            setRBGColorF(1, 0.82F, 0.55F);
        } else {
            float shade = 0.85F + rand.nextFloat() * 0.15F;
            setRBGColorF(shade, Math.min(1, shade + 0.05F), 1);
        }
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (particleAge++ >= particleMaxAge) {
            setDead();
            return;
        }
        if (!minion.isDead) {
            anchorX = minion.posX;
            anchorY = minion.boundingBox.minY;
            anchorZ = minion.posZ;
        }

        double targetX = anchorX + localTargetX;
        double targetY = anchorY + localTargetY;
        double targetZ = anchorZ + localTargetZ;
        double deltaX = targetX - posX;
        double deltaY = targetY - posY;
        double deltaZ = targetZ - posZ;
        double distance = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
        if (distance <= ARRIVAL_DISTANCE) {
            setDead();
            return;
        }

        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.9;
        motionY *= 0.9;
        motionZ *= 0.9;
        double acceleration = 0.025 + 0.04 * particleAge / particleMaxAge;
        motionX = clamp(motionX + deltaX / distance * acceleration);
        motionY = clamp(motionY + deltaY / distance * acceleration);
        motionZ = clamp(motionZ + deltaZ / distance * acceleration);
        if (distance < 0.4) {
            particleScale *= 0.9F;
        }
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {
        float minU = particleIcon.getInterpolatedU(particleTextureJitterX / 4 * 16);
        float maxU = particleIcon.getInterpolatedU((particleTextureJitterX + 1) / 4 * 16);
        float minV = particleIcon.getInterpolatedV(particleTextureJitterY / 4 * 16);
        float maxV = particleIcon.getInterpolatedV((particleTextureJitterY + 1) / 4 * 16);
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

    @Override
    public int getFXLayer() {
        return 1;
    }

    private static double radiusAt(double localY) {
        if (localY < 0.72) {
            return 0.38;
        }
        if (localY < 1.3) {
            return 0.31;
        }
        return 0.3;
    }

    private static double clamp(double value) {
        return MathHelper.clamp_float((float) value, (float) -MAX_SPEED, (float) MAX_SPEED);
    }
}
