package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Shared entry point for the shader-safe vanilla large explosion animation. */
@SideOnly(Side.CLIENT)
final class LargeExplosionEffects {

    static void spawn(World world, double x, double y, double z) {
        spawn(world, x, y, z, false);
    }

    static void spawnAdditive(World world, double x, double y, double z) {
        spawn(world, x, y, z, true);
    }

    static void spawnHuge(World world, double x, double y, double z) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new EntityDepthSafeHugeExplodeFX(world, x, y, z));
    }

    private static void spawn(World world, double x, double y, double z, boolean additive) {
        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.effectRenderer
            .addEffect(new EntityDepthSafeLargeExplodeFX(minecraft.getTextureManager(), world, x, y, z, additive));
    }

    private LargeExplosionEffects() {}
}
