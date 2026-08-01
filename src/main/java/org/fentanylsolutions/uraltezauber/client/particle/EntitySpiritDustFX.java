package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The shaded single-pixel dust used around Wizardry's spirit creatures. */
@SideOnly(Side.CLIENT)
final class EntitySpiritDustFX extends EntityFX {

    EntitySpiritDustFX(World world, double x, double y, double z) {
        super(world, x, y, z);
        setParticleTextureIndex(0);
        setSize(0.01F, 0.01F);
        particleScale *= rand.nextFloat() + 0.2F;
        particleMaxAge = (int) (16 / (Math.random() * 0.8 + 0.2));
        setRBGColorF(0.8F, 0.8F, 1);
    }
}
