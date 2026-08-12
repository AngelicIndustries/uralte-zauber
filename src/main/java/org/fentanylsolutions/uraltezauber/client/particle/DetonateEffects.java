package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-only official Detonate flame trail and huge explosion. */
@SideOnly(Side.CLIENT)
public final class DetonateEffects {

    public static void spawnExplosion(World world, double x, double y, double z) {
        LargeExplosionEffects.spawnHuge(world, x, y, z);
    }

    private DetonateEffects() {}
}
