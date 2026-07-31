package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Full-bright, colliding Wizardry ice fragment with gravity. */
@SideOnly(Side.CLIENT)
final class EntityMagicIceFX extends EntityFX {

    EntityMagicIceFX(World world, double x, double y, double z, double velocityX, double velocityY, double velocityZ,
        int lifetime, IIcon icon) {
        super(world, x, y, z);
        motionX = velocityX;
        motionY = velocityY;
        motionZ = velocityZ;
        particleMaxAge = lifetime;
        particleScale *= 0.75F;
        particleGravity = 1;
        noClip = false;
        setRBGColorF(1, 1, 1);
        setParticleIcon(icon);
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
