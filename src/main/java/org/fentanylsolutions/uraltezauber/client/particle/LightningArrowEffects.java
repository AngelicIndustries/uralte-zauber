package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningArrow;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official animated spark trail and eight-spark Lightning Arrow impact. */
@SideOnly(Side.CLIENT)
public final class LightningArrowEffects {

    private static final int IMPACT_SPARKS = 8;

    public static void spawnTrail(EntityLightningArrow arrow) {
        spawnSpark(arrow.worldObj, arrow.posX, arrow.posY, arrow.posZ);
    }

    public static void spawnImpact(World world, double x, double y, double z) {
        for (int index = 0; index < IMPACT_SPARKS; index++) {
            spawnSpark(
                world,
                x + (world.rand.nextDouble() * 2 - 1),
                y + (world.rand.nextDouble() * 2 - 1),
                z + (world.rand.nextDouble() * 2 - 1));
        }
    }

    private static void spawnSpark(World world, double x, double y, double z) {
        IIcon[] animation = MagicMissileEffects.randomLightningAnimation(world.rand);
        if (animation[0] != null) {
            Minecraft.getMinecraft().effectRenderer.addEffect(new EntityMagicSparkFX(world, x, y, z, animation));
        }
    }

    private LightningArrowEffects() {}
}
