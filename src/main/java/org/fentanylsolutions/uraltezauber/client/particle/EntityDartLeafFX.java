package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Wizardry 1.12's leaf particle as used by Dart. Each particle keeps one
 * randomly selected leaf sprite; the sprite array is a set of variants, not
 * animation frames.
 */
@SideOnly(Side.CLIENT)
final class EntityDartLeafFX extends EntityFX {

    EntityDartLeafFX(World world, double x, double y, double z, int lifetime, IIcon icon) {
        this(world, x, y, z, lifetime, icon, 0, -0.03, 0, 1.4F, 0);
    }

    EntityDartLeafFX(World world, double x, double y, double z, int lifetime, IIcon icon, double velocityX,
        double velocityY, double velocityZ, float scale, float gravity) {
        super(world, x, y, z);
        motionX = velocityX;
        motionY = velocityY;
        motionZ = velocityZ;
        particleMaxAge = lifetime;
        particleScale *= scale;
        particleGravity = gravity;
        noClip = true;
        setRBGColorF(0.1F + 0.3F * rand.nextFloat(), 0.5F + 0.3F * rand.nextFloat(), 0.1F);
        setParticleIcon(icon);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (particleAge > particleMaxAge / 2) {
            particleAlpha = 1 - ((float) particleAge - (float) (particleMaxAge / 2)) / (float) particleMaxAge;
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
}
