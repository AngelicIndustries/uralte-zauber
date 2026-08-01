package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.BanishBlinkEffect;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official portal and dark-magic visuals for Banish. */
@SideOnly(Side.CLIENT)
public final class BanishEffects {

    private static final double PARTICLE_SPACING = 0.85;
    private static final double PARTICLE_JITTER = 0.1;
    private static final int DEPARTURE_PARTICLE_COUNT = 10;

    public static void spawnRay(Vec3 origin, Vec3 direction, double distance) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            return;
        }

        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            world.spawnParticle("portal", x, y - 0.5, z, 0, 0, 0);
            minecraft.effectRenderer.addEffect(new EntityDarkMagicFX(world, x, y, z, 0.2F, 0, 0.2F));
        }
    }

    public static void spawnDeparture(World world, EntityLivingBase target, double x, double y, double z) {
        double height = target == null ? 1.8 : target.height;
        for (int index = 0; index < DEPARTURE_PARTICLE_COUNT; index++) {
            world.spawnParticle(
                "portal",
                x,
                y + height * world.rand.nextFloat(),
                z,
                world.rand.nextDouble() - 0.5,
                world.rand.nextDouble() - 0.5,
                world.rand.nextDouble() - 0.5);
        }
        if (target == Minecraft.getMinecraft().thePlayer) {
            BanishBlinkEffect.play();
        }
    }

    private BanishEffects() {}
}
