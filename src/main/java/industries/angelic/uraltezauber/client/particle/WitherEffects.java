package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A ragged black streak with short splinters of dying light. */
@SideOnly(Side.CLIENT)
final class WitherEffects {

    static void spawn(Vec3 origin, Vec3 direction, double distance, float scale) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || distance <= 0) return;
        IIcon[] icons = MagicMissileEffects.sparkleIcons();
        ParticleRay ray = new ParticleRay(origin, direction);
        float power = (scale - 1) * .5F;
        // Join irregular bends with soot. Pin the ends to the wand and the hit.
        int bends = Math.min(32, (int) Math.ceil(distance / .85));
        int steps = 3 + Math.round(5 * power);
        double lastX = 0, lastY = 0;
        for (int i = 1; i <= bends; i++) {
            double width = i == bends ? 0 : (.08 + .32 * power) * ParticleRay.taper(i * distance / bends);
            double x = (world.rand.nextDouble() * 2 - 1) * width;
            double y = (world.rand.nextDouble() * 2 - 1) * width;
            Vec3 drift = ray.point(0, x * .14, y * .14);
            for (int k = 1; k <= steps; k++) {
                double t = (double) k / steps;
                double along = (i - 1 + t) * distance / bends;
                float taper = ParticleRay.taper(along);
                Vec3 point = ray.point(along, lastX + t * (x - lastX), lastY + t * (y - lastY));
                minecraft.effectRenderer.addEffect(
                    new EntityDarkMagicFX(world, point.xCoord, point.yCoord, point.zCoord, .06F, 0, .055F)
                        .scale(taper * (1.3F + 1.6F * power)));
                if (icons[0] == null || k % 2 == 0) continue;
                minecraft.effectRenderer.addEffect(
                    new EntityMagicSparkleFX(
                        world,
                        point.xCoord,
                        point.yCoord,
                        point.zCoord,
                        drift.xCoord - origin.xCoord,
                        drift.yCoord - origin.yCoord,
                        drift.zCoord - origin.zCoord,
                        8 + world.rand.nextInt(6),
                        icons,
                        .9F,
                        .1F,
                        .32F,
                        .17F,
                        0,
                        .14F).scale(taper * (.9F + power)));
            }
            lastX = x;
            lastY = y;
        }
    }

    private WitherEffects() {}
}
