package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A jet of venom breaking into bright falling droplets towards the victim. */
@SideOnly(Side.CLIENT)
final class PoisonEffects {

    static void spawn(Vec3 origin, Vec3 direction, double distance, float scale) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || distance <= 0) return;
        IIcon[] icons = MagicMissileEffects.sparkleIcons();
        ParticleRay ray = new ParticleRay(origin, direction);
        float power = (scale - 1) * .5F;
        int samples = Math.min(144, (int) Math.ceil(distance * (2 + 6 * power)));
        for (int i = 1; i <= samples; i++) {
            double t = (double) i / samples;
            float taper = ParticleRay.taper(distance * t);
            double spread = (.08 + .31 * power) * Math.sqrt(t) * taper;
            double a = world.rand.nextGaussian() * spread;
            double b = world.rand.nextGaussian() * spread;
            Vec3 point = ray.point(distance * t, a * .45, b * .45);
            minecraft.effectRenderer.addEffect(
                new EntityDarkMagicFX(world, point.xCoord, point.yCoord, point.zCoord, .24F, .62F, .025F)
                    .scale(taper * (1 + power)));
            if (icons[0] == null) continue;
            Vec3 drop = ray.point(distance * t, a, b);
            double speed = .045 + world.rand.nextDouble() * .1;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    drop.xCoord,
                    drop.yCoord,
                    drop.zCoord,
                    direction.xCoord * speed,
                    direction.yCoord * speed - world.rand.nextDouble() * .075 * taper,
                    direction.zCoord * speed,
                    9 + world.rand.nextInt(8),
                    icons,
                    .72F,
                    1,
                    .1F,
                    .12F,
                    .44F,
                    .015F).scale(taper * (1 + 1.4F * power)));
        }
    }

    private PoisonEffects() {}
}
