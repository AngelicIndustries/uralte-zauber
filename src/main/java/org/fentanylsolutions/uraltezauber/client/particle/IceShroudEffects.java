package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official cast burst and persistent sparkle-and-snow ambience for Ice Shroud. */
@SideOnly(Side.CLIENT)
public final class IceShroudEffects {

    public static void spawnAmbient(EntityLivingBase entity) {
        World world = entity.worldObj;
        double x = entity.posX + (world.rand.nextDouble() - 0.5) * entity.width;
        double y = entity.boundingBox.minY + world.rand.nextDouble() * entity.height;
        double z = entity.posZ + (world.rand.nextDouble() - 0.5) * entity.width;
        float brightness = 0.5F + world.rand.nextFloat() / 2;
        if (MagicMissileEffects.sparkleIcons()[0] != null) {
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    48 + world.rand.nextInt(12),
                    MagicMissileEffects.sparkleIcons(),
                    brightness,
                    brightness + 0.1F,
                    1,
                    brightness,
                    brightness + 0.1F,
                    1).gravity(1));
        }
        world.spawnParticle("snowshovel", x, y, z, 0, 0, 0);
    }

    private IceShroudEffects() {}
}
