package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.entity.EntityHealBuffFX;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class HealEffects {

    private static final int SPARKLE_COUNT = 10;

    public static void spawn(EntityLivingBase target) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = target.worldObj;
        if (MagicMissileEffects.sparkleIcons()[0] != null) {
            for (int index = 0; index < SPARKLE_COUNT; index++) {
                double x = target.posX + world.rand.nextDouble() * 2 - 1;
                double y = target.boundingBox.minY + target.getEyeHeight() - 0.5 + world.rand.nextDouble();
                double z = target.posZ + world.rand.nextDouble() * 2 - 1;
                minecraft.effectRenderer.addEffect(
                    new EntityMagicSparkleFX(
                        world,
                        x,
                        y,
                        z,
                        0,
                        0.1,
                        0,
                        48 + world.rand.nextInt(12),
                        MagicMissileEffects.sparkleIcons(),
                        1,
                        1,
                        0.3F,
                        1,
                        1,
                        0.3F));
            }
        }
        world.spawnEntityInWorld(new EntityHealBuffFX(world, target));
    }

    private HealEffects() {}
}
