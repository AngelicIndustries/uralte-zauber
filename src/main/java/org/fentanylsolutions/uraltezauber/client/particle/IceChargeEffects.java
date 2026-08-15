package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official falling ice and pale-blue dark-magic burst for Ice Charge impacts. */
@SideOnly(Side.CLIENT)
public final class IceChargeEffects {

    public static void spawn(double x, double y, double z, float blastMultiplier) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || !IceShardEffects.iceIconsReady()) {
            return;
        }
        LargeExplosionEffects.spawn(world, x, y, z);
        int count = (int) Math.ceil(30 * blastMultiplier);
        double spread = 2 * blastMultiplier;
        for (int index = 0; index < count; index++) {
            double[] icePosition = randomPointInSphere(world.rand, x, y, z, spread);
            minecraft.effectRenderer.addEffect(
                new EntityMagicIceFX(
                    world,
                    icePosition[0],
                    icePosition[1],
                    icePosition[2],
                    0,
                    0,
                    0,
                    35,
                    IceShardEffects.randomIceIcon(world)));

            double[] magicPosition = randomPointInSphere(world.rand, x, y, z, spread);
            float brightness = 0.4F + world.rand.nextFloat() * 0.5F;
            minecraft.effectRenderer.addEffect(
                new EntityDarkMagicFX(
                    world,
                    magicPosition[0],
                    magicPosition[1],
                    magicPosition[2],
                    brightness,
                    brightness + 0.1F,
                    1));
        }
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

    private IceChargeEffects() {}
}
