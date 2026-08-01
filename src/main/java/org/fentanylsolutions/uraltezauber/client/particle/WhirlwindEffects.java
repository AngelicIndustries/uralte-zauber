package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official midpoint cloud burst for Whirlwind. */
@SideOnly(Side.CLIENT)
public final class WhirlwindEffects {

    private static final int PARTICLE_COUNT = 10;

    public static void spawn(Vec3 origin, Vec3 direction, double distance) {
        World world = Minecraft.getMinecraft().theWorld;
        if (world == null) {
            return;
        }
        double centerX = origin.xCoord + direction.xCoord * distance * 0.5;
        double centerY = origin.yCoord + direction.yCoord * distance * 0.5;
        double centerZ = origin.zCoord + direction.zCoord * distance * 0.5;
        for (int index = 0; index < PARTICLE_COUNT; index++) {
            world.spawnParticle(
                "cloud",
                centerX + world.rand.nextDouble() - 0.5,
                centerY + world.rand.nextDouble() - 0.5,
                centerZ + world.rand.nextDouble() - 0.5,
                direction.xCoord,
                direction.yCoord,
                direction.zCoord);
        }
    }

    private WhirlwindEffects() {}
}
