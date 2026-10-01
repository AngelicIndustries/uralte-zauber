package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Pink spell-disruption ray. */
@SideOnly(Side.CLIENT)
final class ArcaneJammerEffects {

    private static final double PARTICLE_SPACING = 0.85;
    private static final double PARTICLE_JITTER = 0.1;

    static void spawn(Vec3 origin, Vec3 direction, double distance) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (world == null || sparkleIcons[0] == null) {
            return;
        }

        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    12 + world.rand.nextInt(8),
                    sparkleIcons,
                    0.9F,
                    0.3F,
                    0.7F,
                    0.9F,
                    0.3F,
                    0.7F));
        }
    }

    private ArcaneJammerEffects() {}
}
