package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official green Poison Bomb burst, deliberately without a refraction effect. */
@SideOnly(Side.CLIENT)
public final class PoisonBombEffects {

    public static void spawn(double x, double y, double z, float blastMultiplier) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (world == null || sparkleIcons[0] == null) {
            return;
        }

        float flashRed = 0.2F + world.rand.nextFloat() * 0.3F;
        minecraft.effectRenderer.addEffect(
            new EntityMagicFlashFX(world, x, y, z, flashRed, 0.6F, 0, flashRed, 0.6F, 0, 5 * blastMultiplier, true));

        int count = (int) Math.ceil(60 * blastMultiplier);
        double spread = 2 * blastMultiplier;
        for (int index = 0; index < count; index++) {
            double[] sparklePosition = randomPointInSphere(world.rand, x, y, z, spread);
            float sparkleRed = 0.2F + world.rand.nextFloat() * 0.3F;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    sparklePosition[0],
                    sparklePosition[1],
                    sparklePosition[2],
                    0,
                    0,
                    0,
                    35,
                    sparkleIcons,
                    sparkleRed,
                    0.6F,
                    0,
                    sparkleRed,
                    0.6F,
                    0).scale(2));

            double[] magicPosition = randomPointInSphere(world.rand, x, y, z, spread);
            minecraft.effectRenderer.addEffect(
                new EntityDarkMagicFX(
                    world,
                    magicPosition[0],
                    magicPosition[1],
                    magicPosition[2],
                    0.2F + world.rand.nextFloat() * 0.2F,
                    0.8F,
                    0));
        }
        LargeExplosionEffects.spawnAdditive(world, x, y, z);
    }

    private static double[] randomPointInSphere(Random random, double x, double y, double z, double radius) {
        if (radius <= 0) {
            return new double[] { x, y, z };
        }
        double offsetX;
        double offsetY;
        double offsetZ;
        do {
            offsetX = random.nextDouble() * 2 - 1;
            offsetY = random.nextDouble() * 2 - 1;
            offsetZ = random.nextDouble() * 2 - 1;
        } while (offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ > 1);
        return new double[] { x + offsetX * radius, y + offsetY * radius, z + offsetZ * radius };
    }

    private PoisonBombEffects() {}
}
