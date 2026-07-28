package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntityMagicSparkleFX extends EntityFX {

    private static final float INITIAL_RED = 1;
    private static final float INITIAL_GREEN = 1;
    private static final float INITIAL_BLUE = 0.65f;
    private static final float FADE_RED = 0.7f;
    private static final float FADE_GREEN = 0;
    private static final float FADE_BLUE = 1;

    private final IIcon[] animation;

    EntityMagicSparkleFX(World world, double x, double y, double z, double velocityX, double velocityY,
        double velocityZ, int lifetime, IIcon[] animation) {
        super(world, x, y, z);
        this.animation = animation;
        motionX = velocityX;
        motionY = velocityY;
        motionZ = velocityZ;
        particleMaxAge = lifetime;
        particleScale *= 0.75f;
        noClip = true;
        setRBGColorF(INITIAL_RED, INITIAL_GREEN, INITIAL_BLUE);
        setParticleIcon(animation[0]);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        float age = Math.min(1, (float) particleAge / particleMaxAge);
        particleRed = mix(INITIAL_RED, FADE_RED, age);
        particleGreen = mix(INITIAL_GREEN, FADE_GREEN, age);
        particleBlue = mix(INITIAL_BLUE, FADE_BLUE, age);
        setParticleIcon(animation[Math.min((int) (age * animation.length), animation.length - 1)]);
        if (particleAge > particleMaxAge / 2) {
            particleAlpha = 1 - (float) (particleAge - particleMaxAge / 2) / particleMaxAge;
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

    private static float mix(float first, float second, float proportion) {
        return first + (second - first) * proportion;
    }
}
