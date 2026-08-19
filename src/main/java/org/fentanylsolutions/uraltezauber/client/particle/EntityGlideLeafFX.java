package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The shaded, colliding leaf used by the original Glide particle pair. */
@SideOnly(Side.CLIENT)
final class EntityGlideLeafFX extends EntityFX {

    EntityGlideLeafFX(World world, double x, double y, double z, IIcon icon) {
        super(world, x, y, z);
        motionX = 0;
        motionY = -0.03;
        motionZ = 0;
        particleMaxAge = 20;
        particleScale *= 1.4F;
        particleGravity = 0;
        noClip = false;
        setRBGColorF(0.1F + 0.3F * rand.nextFloat(), 0.5F + 0.3F * rand.nextFloat(), 0.1F);
        setParticleIcon(icon);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (particleAge > particleMaxAge / 2) {
            particleAlpha = 1 - ((float) particleAge - (float) (particleMaxAge / 2)) / particleMaxAge;
        }
    }

    @Override
    public int getFXLayer() {
        return 1;
    }
}
