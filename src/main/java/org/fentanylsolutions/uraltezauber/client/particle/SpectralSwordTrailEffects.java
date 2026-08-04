package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Short full-bright sparkle remnants left at the spectral sword's previous blade positions. */
@SideOnly(Side.CLIENT)
public final class SpectralSwordTrailEffects {

    public static void spawn(World world, Vec3 position) {
        if (world == null || position == null || MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        double driftX = (world.rand.nextDouble() - 0.5) * 0.006;
        double driftY = (world.rand.nextDouble() - 0.5) * 0.006;
        double driftZ = (world.rand.nextDouble() - 0.5) * 0.006;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                world,
                position.xCoord,
                position.yCoord,
                position.zCoord,
                driftX,
                driftY,
                driftZ,
                10 + world.rand.nextInt(4),
                MagicMissileEffects.sparkleIcons(),
                0.33F,
                1,
                0.52F,
                0.18F,
                0.82F,
                0.38F).scale(0.45F));
    }

    private SpectralSwordTrailEffects() {}
}
