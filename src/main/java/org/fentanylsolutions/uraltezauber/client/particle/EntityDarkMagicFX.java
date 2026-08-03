package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntityDarkMagicFX extends EntityFX {

    private static final int BASE_TEXTURE_INDEX = 128;

    EntityDarkMagicFX(World world, double x, double y, double z, float red, float green, float blue) {
        super(world, x, y, z);
        motionY *= 0.20000000298023224D;
        setRBGColorF(red, green, blue);
        particleScale *= 0.75F;
        particleMaxAge = (int) (8.0D / (Math.random() * 0.8D + 0.2D));
        noClip = false;
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (particleAge++ >= particleMaxAge) {
            setDead();
        }
        setParticleTextureIndex(BASE_TEXTURE_INDEX + (7 - particleAge * 8 / particleMaxAge));
        motionY += 0.004D;
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.9599999785423279D;
        motionY *= 0.9599999785423279D;
        motionZ *= 0.9599999785423279D;
        if (onGround) {
            motionX *= 0.699999988079071D;
            motionZ *= 0.699999988079071D;
        }
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return 15728880;
    }

    @Override
    public int getFXLayer() {
        return 0;
    }

    EntityDarkMagicFX scale(float multiplier) {
        particleScale *= multiplier;
        return this;
    }
}
