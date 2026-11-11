package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

/** The moment a cracked forcefield bursts: a flash at the hole it broke at, and splinters and sparks flying out. */
public final class ForcefieldShatterEffects {

    private static final int SPARKS = 30;

    /** Bursts at the hole (hx, hy, hz) of a field of {@code radius} centred at (x, y, z). */
    public static void spawnBurst(World world, double hx, double hy, double hz, double x, double y, double z,
        double radius) {
        if (world == null) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        Random random = world.rand;
        minecraft.effectRenderer
            .addEffect(new EntityMagicFlashFX(world, hx, hy, hz, 0.9F, 0.97F, 1, 0.55F, 0.8F, 1, 1.4F, true));
        if (IceShardEffects.iceIconsReady()) {
            int splinters = (int) Math.min(120, 6 * radius * radius);
            for (int i = 0; i < splinters; i++) {
                double[] at = onSphere(random);
                double speed = 0.15 + random.nextDouble() * 0.25;
                EntityMagicIceFX splinter = new EntityMagicIceFX(
                    world,
                    x + at[0] * radius,
                    y + at[1] * radius,
                    z + at[2] * radius,
                    at[0] * speed,
                    at[1] * speed + 0.06,
                    at[2] * speed,
                    16 + random.nextInt(14),
                    IceShardEffects.randomIceIcon(world));
                splinter.setRBGColorF(0.82F, 0.93F, 1);
                minecraft.effectRenderer.addEffect(splinter);
            }
        }
        double dx = hx - x, dy = hy - y, dz = hz - z, length = Math.max(1.0E-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
        for (int i = 0; i < SPARKS; i++) {
            double speed = 0.25 + random.nextDouble() * 0.35;
            world.spawnParticle(
                "fireworksSpark",
                hx,
                hy,
                hz,
                dx / length * speed + random.nextGaussian() * 0.12,
                dy / length * speed + random.nextGaussian() * 0.12,
                dz / length * speed + random.nextGaussian() * 0.12);
        }
    }

    private static double[] onSphere(Random random) {
        double yaw = random.nextDouble() * Math.PI * 2, pitch = Math.acos(random.nextDouble() * 2 - 1);
        return new double[] { Math.sin(pitch) * Math.cos(yaw), Math.cos(pitch), Math.sin(pitch) * Math.sin(yaw) };
    }

    private ForcefieldShatterEffects() {}
}
