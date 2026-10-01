package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class IceAgeEffects {

    public static void spawn(World world, double x, double y, double z, double radius) {
        if (world == null || !Double.isFinite(radius) || radius <= 0 || radius > 32) return;
        for (int i = 0; i < 100; i++) {
            double angle = world.rand.nextDouble() * Math.PI * 2,
                r = 0.5 + world.rand.nextDouble() * Math.max(0, radius - 0.5);
            IIcon icon = FrostRayEffects.randomSnowIcon(world);
            if (icon == null) return;
            Minecraft.getMinecraft().effectRenderer
                .addEffect(new OrbitingSnow(world, x, y + world.rand.nextDouble() * 3, z, r, angle, icon));
        }
        IIcon[] clouds = new IIcon[4];
        for (int i = 0; i < clouds.length; i++) {
            clouds[i] = SmokeBombEffects.randomCloudIcon(world);
            if (clouds[i] == null) return;
        }
        Minecraft.getMinecraft().effectRenderer
            .addEffect(new EntitySmokeCloudFX(world, x, y, z, clouds, 60, Math.max(0.5, radius - 0.5), true));
    }

    private static final class OrbitingSnow extends net.minecraft.client.particle.EntityFX {

        private final double centerX, centerY, centerZ, radius, startAngle;

        OrbitingSnow(World world, double x, double y, double z, double radius, double angle, IIcon icon) {
            super(world, x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius);
            centerX = x;
            centerY = y;
            centerZ = z;
            this.radius = radius;
            startAngle = angle;
            particleMaxAge = 35 + world.rand.nextInt(25);
            particleScale = 1.2F;
            noClip = true;
            setParticleIcon(icon);
        }

        @Override
        public void onUpdate() {
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            if (particleAge++ >= particleMaxAge) {
                setDead();
                return;
            }
            double angle = startAngle + particleAge * 0.06 / Math.max(0.5, radius);
            setPosition(
                centerX + Math.cos(angle) * radius,
                centerY - 0.006 * particleAge,
                centerZ + Math.sin(angle) * radius);
            particleAlpha = Math.min(1, (particleMaxAge - particleAge) / 15F);
        }

        @Override
        public int getFXLayer() {
            return 1;
        }

        @Override
        public int getBrightnessForRender(float partial) {
            return 15728880;
        }
    }

    private IceAgeEffects() {}
}
