package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntityMagicLeafFX extends EntityFX {

    EntityMagicLeafFX(World world, double x, double y, double z, int lifetime, IIcon[] variants) {
        super(world, x, y, z, 0, -0.01, 0);
        motionX = 0;
        motionY = -0.01;
        motionZ = 0;
        particleMaxAge = lifetime;
        particleScale *= 0.75F;
        noClip = true;
        setRBGColorF(0.1F + 0.3F * rand.nextFloat(), 0.5F + 0.3F * rand.nextFloat(), 0.1F);
        setParticleIcon(variants[rand.nextInt(variants.length)]);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        float progress = Math.min(1, (float) particleAge / particleMaxAge);
        if (particleAge > particleMaxAge / 2) {
            particleAlpha = 2 * (1 - progress);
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

    EntityMagicLeafFX scale(float multiplier) {
        particleScale *= multiplier;
        return this;
    }
}
