package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RaySpellEffects {

    private static final double PARTICLE_SPACING = 0.85;
    private static final double PARTICLE_JITTER = 0.1;

    public static void spawn(ResourceLocation effectId, Vec3 origin, Vec3 direction, double distance) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || !SpellIds.FREEZE.equals(effectId) || MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            float brightness = 0.5F + world.rand.nextFloat() / 2;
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
                    MagicMissileEffects.sparkleIcons(),
                    brightness,
                    brightness + 0.1F,
                    1,
                    brightness,
                    brightness + 0.1F,
                    1));
            world.spawnParticle("snowshovel", x, y, z, 0, 0, 0);
        }
    }

    private RaySpellEffects() {}
}
