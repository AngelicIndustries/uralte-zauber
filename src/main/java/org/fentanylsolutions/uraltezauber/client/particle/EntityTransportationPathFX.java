package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntityTransportationPathFX extends EntityFX {

    EntityTransportationPathFX(World world, double x, double y, double z, IIcon icon) {
        super(world, x, y, z);
        particleMaxAge = 200;
        particleScale = 2.5F;
        noClip = true;
        setRBGColorF(0x86 / 255F, 1, 0x65 / 255F);
        setParticleIcon(icon);
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (particleAge++ >= particleMaxAge) {
            setDead();
            return;
        }
        if (particleAge > particleMaxAge / 2) {
            particleAlpha = 1 - 2F * (particleAge - particleMaxAge / 2F) / particleMaxAge;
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
