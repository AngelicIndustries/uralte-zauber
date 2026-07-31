package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntitySpellParticleFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.FirebombShockwaves;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official orange flash, animated fire, and dark-magic Firebomb burst. */
@SideOnly(Side.CLIENT)
public final class FirebombEffects {

    public static void spawn(double x, double y, double z, float blastMultiplier) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        IIcon[] firstAnimation = world == null ? null : FlameRayEffects.randomFlameAnimation(world);
        if (world == null || firstAnimation == null) {
            return;
        }

        minecraft.effectRenderer
            .addEffect(new EntityMagicFlashFX(world, x, y, z, 1, 0.6F, 0, 1, 0.15F, 0, 3 * blastMultiplier, true));
        FirebombShockwaves.spawn(world, x, y, z, blastMultiplier);
        int count = (int) Math.ceil(60 * blastMultiplier);
        double spread = 2 * blastMultiplier;
        for (int index = 0; index < count; index++) {
            double[] flamePosition = randomPointInSphere(world.rand, x, y, z, spread);
            IIcon[] animation = index == 0 ? firstAnimation : FlameRayEffects.randomFlameAnimation(world);
            minecraft.effectRenderer.addEffect(
                new EntityMagicFlameFX(
                    world,
                    flamePosition[0],
                    flamePosition[1],
                    flamePosition[2],
                    (world.rand.nextDouble() - 0.5) * 0.08,
                    world.rand.nextDouble() * 0.08,
                    (world.rand.nextDouble() - 0.5) * 0.08,
                    animation,
                    10 + world.rand.nextInt(4),
                    2 + world.rand.nextFloat(),
                    false));

            double[] magicPosition = randomPointInSphere(world.rand, x, y, z, spread);
            EntitySpellParticleFX magic = new EntitySpellParticleFX(
                world,
                magicPosition[0],
                magicPosition[1],
                magicPosition[2],
                0,
                0,
                0);
            magic.setRBGColorF(1, 0.2F + world.rand.nextFloat() * 0.4F, 0);
            minecraft.effectRenderer.addEffect(magic);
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

    private FirebombEffects() {}
}
