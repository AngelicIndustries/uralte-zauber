package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntityMagicLeafFX extends EntityFX {

    private final IIcon[] animation;

    EntityMagicLeafFX(World world, double x, double y, double z, int lifetime, IIcon[] animation) {
        super(world, x, y, z, 0, -0.01, 0);
        this.animation = animation;
        motionX = 0;
        motionY = -0.01;
        motionZ = 0;
        particleMaxAge = lifetime;
        particleScale *= 0.75F;
        noClip = true;
        setParticleIcon(animation[0]);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        float progress = Math.min(1, (float) particleAge / particleMaxAge);
        setParticleIcon(animation[Math.min((int) (progress * animation.length), animation.length - 1)]);
        if (particleAge > particleMaxAge / 2) {
            particleAlpha = 2 * (1 - progress);
        }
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
