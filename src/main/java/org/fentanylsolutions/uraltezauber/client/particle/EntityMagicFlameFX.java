package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntityMagicFlameFX extends EntityFX {

    private final IIcon[] animation;

    EntityMagicFlameFX(World world, double x, double y, double z, double velocityX, double velocityY, double velocityZ,
        IIcon[] animation) {
        super(world, x, y, z);
        this.animation = animation;
        motionX = velocityX;
        motionY = velocityY;
        motionZ = velocityZ;
        particleMaxAge = 12 + rand.nextInt(4);
        particleScale = 1;
        noClip = false;
        setRBGColorF(1, 1, 1);
        setParticleIcon(animation[0]);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        float progress = Math.min(1, (float) particleAge / particleMaxAge);
        setParticleIcon(animation[Math.min((int) (progress * animation.length), animation.length - 1)]);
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
