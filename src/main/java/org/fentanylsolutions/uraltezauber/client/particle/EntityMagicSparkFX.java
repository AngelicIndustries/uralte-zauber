package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Exact 1.12-style Spark particle: four animation frames over three ticks,
 * full brightness, constant opacity, and the Spark-specific 1.4 scale.
 */
@SideOnly(Side.CLIENT)
final class EntityMagicSparkFX extends EntityFX {

    private final IIcon[] animation;

    EntityMagicSparkFX(World world, double x, double y, double z, IIcon[] animation) {
        super(world, x, y, z);
        this.animation = animation;
        particleMaxAge = 3;
        particleScale *= 1.4F;
        noClip = true;
        setRBGColorF(1, 1, 1);
        setParticleIcon(animation[0]);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        float age = Math.min(1, (float) particleAge / particleMaxAge);
        setParticleIcon(animation[Math.min((int) (age * animation.length), animation.length - 1)]);
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return 15728880;
    }

    @Override
    public int getFXLayer() {
        return 1;
    }

    EntityMagicSparkFX scale(float multiplier) {
        particleScale *= multiplier;
        return this;
    }
}
