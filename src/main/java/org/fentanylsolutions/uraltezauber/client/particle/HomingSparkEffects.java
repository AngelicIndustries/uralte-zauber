package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.entity.EntityHomingSpark;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact eight-spark impact burst used by official Homing Spark. */
@SideOnly(Side.CLIENT)
public final class HomingSparkEffects {

    private static final int IMPACT_SPARKS = 8;

    public static void spawnImpact(EntityHomingSpark spark) {
        World world = spark.worldObj;
        IIcon[] firstAnimation = MagicMissileEffects.lightningIcons();
        if (world == null || firstAnimation[0] == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        for (int index = 0; index < IMPACT_SPARKS; index++) {
            double x = spark.posX + world.rand.nextDouble() - 0.5;
            double y = spark.posY + spark.height / 2 + world.rand.nextDouble() - 0.5;
            double z = spark.posZ + world.rand.nextDouble() - 0.5;
            IIcon[] animation = index == 0 ? firstAnimation : MagicMissileEffects.randomLightningAnimation(world.rand);
            minecraft.effectRenderer.addEffect(new EntityMagicSparkFX(world, x, y, z, animation));
        }
    }

    private HomingSparkEffects() {}
}
