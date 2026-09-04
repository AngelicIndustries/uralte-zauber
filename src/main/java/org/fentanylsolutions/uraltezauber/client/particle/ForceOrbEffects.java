package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact short pale-green sparkle and large-explosion Force Orb impact. */
@SideOnly(Side.CLIENT)
public final class ForceOrbEffects {

    private static final int SPARKLE_COUNT = 20;
    private static final double SPARKLE_RADIUS = 0.25;
    private static final int SPARKLE_LIFETIME = 6;

    public static void spawn(double x, double y, double z) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (world == null || sparkleIcons[0] == null) {
            return;
        }

        for (int index = 0; index < SPARKLE_COUNT; index++) {
            double offsetX = (world.rand.nextDouble() * 2 - 1) * SPARKLE_RADIUS;
            double offsetY = (world.rand.nextDouble() * 2 - 1) * SPARKLE_RADIUS;
            double offsetZ = (world.rand.nextDouble() * 2 - 1) * SPARKLE_RADIUS;
            float brightness = 0.5F + world.rand.nextFloat() * 0.5F;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x + offsetX,
                    y + offsetY,
                    z + offsetZ,
                    offsetX,
                    offsetY,
                    offsetZ,
                    SPARKLE_LIFETIME,
                    sparkleIcons,
                    brightness,
                    1,
                    brightness + 0.2F,
                    brightness,
                    1,
                    brightness + 0.2F));
        }
        world.spawnParticle("largeexplode", x, y, z, 0, 0, 0);
    }

    private ForceOrbEffects() {}
}
