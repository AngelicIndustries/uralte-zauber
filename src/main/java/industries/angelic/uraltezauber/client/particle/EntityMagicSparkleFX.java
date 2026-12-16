package industries.angelic.uraltezauber.client.particle;

import java.util.function.Supplier;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntityMagicSparkleFX extends EntityFX {

    private final IIcon[] animation;
    private Supplier<Vec3> destination;
    private final float initialRed;
    private final float initialGreen;
    private final float initialBlue;
    private final float fadeRed;
    private final float fadeGreen;
    private final float fadeBlue;

    EntityMagicSparkleFX(World world, double x, double y, double z, double velocityX, double velocityY,
        double velocityZ, int lifetime, IIcon[] animation) {
        this(world, x, y, z, velocityX, velocityY, velocityZ, lifetime, animation, 1, 1, 0.65F, 0.7F, 0, 1);
    }

    EntityMagicSparkleFX(World world, double x, double y, double z, double velocityX, double velocityY,
        double velocityZ, int lifetime, IIcon[] animation, float initialRed, float initialGreen, float initialBlue,
        float fadeRed, float fadeGreen, float fadeBlue) {
        super(world, x, y, z);
        this.animation = animation;
        this.initialRed = initialRed;
        this.initialGreen = initialGreen;
        this.initialBlue = initialBlue;
        this.fadeRed = fadeRed;
        this.fadeGreen = fadeGreen;
        this.fadeBlue = fadeBlue;
        motionX = velocityX;
        motionY = velocityY;
        motionZ = velocityZ;
        particleMaxAge = lifetime;
        particleScale *= 0.75f;
        noClip = true;
        setRBGColorF(initialRed, initialGreen, initialBlue);
        setParticleIcon(animation[0]);
    }

    EntityMagicSparkleFX towards(Supplier<Vec3> destination) {
        this.destination = destination;
        return this;
    }

    @Override
    public void onUpdate() {
        if (destination != null && particleAge < particleMaxAge) {
            Vec3 tip = destination.get();
            int left = particleMaxAge - particleAge;
            motionX = (tip.xCoord - posX) / left;
            motionY = (tip.yCoord - posY) / left;
            motionZ = (tip.zCoord - posZ) / left;
        }
        super.onUpdate();
        if (!noClip && onGround) {
            motionX /= 0.699999988079071D;
            motionZ /= 0.699999988079071D;
        }
        float age = Math.min(1, (float) particleAge / particleMaxAge);
        particleRed = mix(initialRed, fadeRed, age);
        particleGreen = mix(initialGreen, fadeGreen, age);
        particleBlue = mix(initialBlue, fadeBlue, age);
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

    EntityMagicSparkleFX scale(float multiplier) {
        particleScale *= multiplier;
        return this;
    }

    EntityMagicSparkleFX collideWithBlocks() {
        noClip = false;
        return this;
    }

    EntityMagicSparkleFX gravity(float gravity) {
        particleGravity = gravity;
        return this;
    }

    private static float mix(float first, float second, float proportion) {
        return first + (second - first) * proportion;
    }
}
