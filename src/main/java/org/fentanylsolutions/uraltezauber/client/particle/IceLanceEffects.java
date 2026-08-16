package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Outward-flying ice fragments for Ice Lance block impacts. */
@SideOnly(Side.CLIENT)
public final class IceLanceEffects {

    private static final int FRAGMENT_COUNT = 10;
    private static final double SPREAD = 0.5;

    public static void spawnImpact(World world, double x, double y, double z) {
        if (world == null || !IceShardEffects.iceIconsReady()) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        for (int index = 0; index < FRAGMENT_COUNT; index++) {
            double offsetX = (world.rand.nextDouble() * 2 - 1) * SPREAD;
            double offsetY = (world.rand.nextDouble() * 2 - 1) * SPREAD;
            double offsetZ = (world.rand.nextDouble() * 2 - 1) * SPREAD;
            minecraft.effectRenderer.addEffect(
                new EntityMagicIceFX(
                    world,
                    x + offsetX,
                    y + offsetY,
                    z + offsetZ,
                    offsetX,
                    offsetY,
                    offsetZ,
                    20 + world.rand.nextInt(10),
                    IceShardEffects.randomIceIcon(world)));
        }
    }

    private IceLanceEffects() {}
}
