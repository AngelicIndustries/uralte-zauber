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
    private static final int MAX_SPARKLE_COUNT = 40;
    private static final double REFERENCE_WIDTH = 0.6;
    private static final double REFERENCE_HEIGHT = 1.8;

    public static void spawn(EntityLivingBase target) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = target.worldObj;
        if (MagicMissileEffects.sparkleIcons()[0] != null) {
            double width = Math.max(target.boundingBox.maxX - target.boundingBox.minX, target.width);
            double height = Math.max(target.boundingBox.maxY - target.boundingBox.minY, target.height);
            double horizontalSpread = Math.max(1, width * 0.65);
            double sizeRatio = Math.max(width / REFERENCE_WIDTH, height / REFERENCE_HEIGHT);
            double boundsBlend = Math.min(1, Math.max(0, (sizeRatio - 1) / 2));
            int sparkleCount = Math.min(
                MAX_SPARKLE_COUNT,
                (int) Math.ceil(
                    SPARKLE_COUNT * Math.cbrt(
                        Math.max(1, width / REFERENCE_WIDTH) * Math.max(1, width / REFERENCE_WIDTH)
                            * Math.max(1, height / REFERENCE_HEIGHT))));
            for (int index = 0; index < sparkleCount; index++) {
                double x = target.posX + (world.rand.nextDouble() * 2 - 1) * horizontalSpread;
                double upstreamY = target.boundingBox.minY + target.getEyeHeight() - 0.5 + world.rand.nextDouble();
                double boundsY = target.boundingBox.minY + world.rand.nextDouble() * height;
                double y = upstreamY + (boundsY - upstreamY) * boundsBlend;
                double z = target.posZ + (world.rand.nextDouble() * 2 - 1) * horizontalSpread;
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
