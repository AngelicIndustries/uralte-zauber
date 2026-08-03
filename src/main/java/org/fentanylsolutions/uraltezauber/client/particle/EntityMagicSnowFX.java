package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Full-bright, colliding Wizardry snow particle with a fixed sprite variant. */
@SideOnly(Side.CLIENT)
final class EntityMagicSnowFX extends EntityFX {

    EntityMagicSnowFX(World world, double x, double y, double z, double velocityX, double velocityY, double velocityZ,
        int lifetime, IIcon icon) {
        super(world, x, y, z);
        motionX = velocityX;
        motionY = velocityY;
        motionZ = velocityZ;
        particleMaxAge = lifetime;
        particleScale *= 0.6F;
        particleGravity = 0;
        noClip = false;
        setRBGColorF(0.9F + 0.1F * rand.nextFloat(), 0.95F + 0.05F * rand.nextFloat(), 1);
        setParticleIcon(icon);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (onGround) {
            motionX /= 0.699999988079071D;
            motionZ /= 0.699999988079071D;
        }
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return 15728880;
    }

    @Override
    public int getFXLayer() {
        return 1;
    }

    EntityMagicSnowFX scale(float multiplier) {
        particleScale *= multiplier;
        return this;
    }
}
