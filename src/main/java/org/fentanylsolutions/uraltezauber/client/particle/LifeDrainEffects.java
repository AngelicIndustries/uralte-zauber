package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class LifeDrainEffects {

    private static final double PARTICLE_SPACING = 0.4;
    private static final double PARTICLE_JITTER = 0.1;
    private static final double PARTICLE_VELOCITY = -0.5;

    static void spawn(Vec3 origin, Vec3 direction, double distance) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            return;
        }
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            if (world.rand.nextInt(5) == 0) {
                minecraft.effectRenderer.addEffect(new EntityDarkMagicFX(world, x, y, z, 0.1F, 0, 0));
            }
            if (sparkleIcons[0] != null) {
                minecraft.effectRenderer.addEffect(
                    new EntityMagicSparkleFX(
                        world,
                        x,
                        y,
                        z,
                        direction.xCoord * PARTICLE_VELOCITY,
                        direction.yCoord * PARTICLE_VELOCITY,
                        direction.zCoord * PARTICLE_VELOCITY,
                        8 + world.rand.nextInt(6),
                        sparkleIcons,
                        0.5F,
                        0,
                        0,
                        0.5F,
                        0,
                        0));
            }
        }
    }

    private LifeDrainEffects() {}
}
