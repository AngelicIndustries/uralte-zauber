package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Persistent-out-of-water bubble particle used by the Bubble ray. */
@SideOnly(Side.CLIENT)
final class EntityMagicBubbleFX extends EntityFX {

    private static final int BUBBLE_TEXTURE_INDEX = 32;

    EntityMagicBubbleFX(World world, double x, double y, double z) {
        super(world, x, y, z);
        setRBGColorF(1, 1, 1);
        setParticleTextureIndex(BUBBLE_TEXTURE_INDEX);
        setSize(0.02F, 0.02F);
        particleScale *= rand.nextFloat() * 0.6F + 0.2F;
        particleMaxAge = (int) (8 / (rand.nextDouble() * 0.8 + 0.2));
        noClip = true;
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        motionY += 0.002;
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.8500000238418579;
        motionY *= 0.8500000238418579;
        motionZ *= 0.8500000238418579;
        if (particleMaxAge-- <= 0) {
            setDead();
        }
    }
}
