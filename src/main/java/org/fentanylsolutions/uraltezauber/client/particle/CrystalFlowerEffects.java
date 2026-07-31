package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class CrystalFlowerEffects {

    public static void spawn(World world, double x, double y, double z, float red, float green, float blue,
        int lifetime) {
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                world,
                x,
                y,
                z,
                0,
                0.01,
                0,
                lifetime,
                MagicMissileEffects.sparkleIcons(),
                red,
                green,
                blue,
                red,
                green,
                blue));
    }

    private CrystalFlowerEffects() {}
}
