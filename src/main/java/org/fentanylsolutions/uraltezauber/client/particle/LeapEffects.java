package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class LeapEffects {

    private static final int CLOUD_COUNT = 10;

    public static void spawn(World world, double originX, double originY, double originZ) {
        for (int index = 0; index < CLOUD_COUNT; index++) {
            double x = originX + world.rand.nextFloat() - 0.5F;
            double z = originZ + world.rand.nextFloat() - 0.5F;
            world.spawnParticle("cloud", x, originY, z, 0, 0, 0);
        }
    }

    private LeapEffects() {}
}
